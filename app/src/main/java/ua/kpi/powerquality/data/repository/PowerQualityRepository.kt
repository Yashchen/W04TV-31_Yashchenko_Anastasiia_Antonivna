package ua.kpi.powerquality.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import ua.kpi.powerquality.core.PowerQualityAnalyzer
import ua.kpi.powerquality.core.PowerQualitySample
import ua.kpi.powerquality.data.local.PowerQualityDao
import ua.kpi.powerquality.data.local.PowerQualityMeasurement
import ua.kpi.powerquality.data.local.TokenStorage
import ua.kpi.powerquality.data.network.NetworkConnectivityChecker
import ua.kpi.powerquality.data.remote.AuthUserDto
import ua.kpi.powerquality.data.remote.RemoteDataSource
import ua.kpi.powerquality.data.remote.RemoteMeasurementDto
import java.io.IOException

/** Repository поєднує локальне сховище Room та віддалений REST API. */
class PowerQualityRepository(
    private val dao: PowerQualityDao,
    private val remoteDataSource: RemoteDataSource,
    private val tokenStorage: TokenStorage,
    private val connectivityChecker: NetworkConnectivityChecker
) {
    fun observeMeasurements(): Flow<List<PowerQualityMeasurement>> = dao.observeAll()

    suspend fun getMeasurement(id: Long): PowerQualityMeasurement? = dao.findById(id)
    suspend fun count(): Int = dao.count()
    suspend fun add(measurement: PowerQualityMeasurement): Long = dao.insert(measurement)
    suspend fun update(measurement: PowerQualityMeasurement) = dao.update(measurement)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clear() = dao.deleteAll()

    /** Вхід через API, збереження JWT та перевірка токена захищеним endpoint /auth/me. */
    suspend fun login(username: String, password: String): AuthUserDto {
        requireInternet()
        val response = withNetworkRetry { remoteDataSource.login(username.trim(), password) }
        tokenStorage.saveTokens(response.accessToken, response.refreshToken)

        return try {
            getAuthenticatedUserWithRefresh()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            tokenStorage.clearTokens()
            throw error
        }
    }

    suspend fun logout() {
        tokenStorage.clearTokens()
    }

    /** Перевіряє токен через /auth/me, за потреби оновлює його та синхронізує дані в Room. */
    suspend fun refreshFromRemote(): Int {
        if (tokenStorage.getAccessToken().isNullOrBlank()) {
            throw IllegalStateException("Спочатку увійдіть у систему, щоб завантажити дані із сервера.")
        }
        requireInternet()
        getAuthenticatedUserWithRefresh()

        val remoteMeasurements = withNetworkRetry { remoteDataSource.getMeasurements() }
        if (remoteMeasurements.isNotEmpty()) {
            dao.insertAll(remoteMeasurements.map { it.toLocalEntity() })
        }
        return remoteMeasurements.size
    }

    /** /auth/me — захищений ресурс. При HTTP 401 виконується оновлення refresh token. */
    private suspend fun getAuthenticatedUserWithRefresh(): AuthUserDto {
        return try {
            withNetworkRetry { remoteDataSource.getCurrentUser() }
        } catch (error: HttpException) {
            if (error.code() != 401) throw error

            val refreshToken = tokenStorage.getRefreshToken()
                ?: throw IllegalStateException("Токен оновлення відсутній. Увійдіть знову.")
            val refreshed = withNetworkRetry { remoteDataSource.refreshToken(refreshToken) }
            tokenStorage.saveTokens(refreshed.accessToken, refreshed.refreshToken)
            withNetworkRetry { remoteDataSource.getCurrentUser() }
        }
    }

    private fun requireInternet() {
        if (!connectivityChecker.isInternetAvailable()) {
            throw IOException("Підключення до інтернету недоступне.")
        }
    }

    /** Один повторний запит після короткої паузи для тимчасових IO-помилок. */
    private suspend fun <T> withNetworkRetry(block: suspend () -> T): T {
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (error: IOException) {
                if (attempt >= 1) throw error
                attempt++
                delay(700)
            }
        }
    }

    private fun RemoteMeasurementDto.toLocalEntity(): PowerQualityMeasurement {
        val sample = PowerQualitySample(
            voltage = voltage,
            frequency = frequency,
            thd = thd,
            powerFactor = powerFactor,
            current = current,
            activePower = activePower,
            measuredAt = "Віддалене вимірювання"
        )
        val normalizedStatus = qualityStatus.trim().uppercase()
        val resolvedStatus = when (normalizedStatus) {
            "GOOD", "WARNING", "CRITICAL" -> normalizedStatus
            else -> PowerQualityAnalyzer.evaluate(sample).name
        }

        return PowerQualityMeasurement(
            id = REMOTE_ID_OFFSET + id,
            voltage = voltage,
            frequency = frequency,
            thd = thd,
            powerFactor = powerFactor,
            current = current,
            activePower = activePower,
            qualityStatus = resolvedStatus,
            measuredAt = measuredAt,
            note = note.orEmpty()
        )
    }

    private companion object {
        // Окремий діапазон ID, щоб записи сервера не конфліктували з локальними.
        const val REMOTE_ID_OFFSET = 1_000_000L
    }
}
