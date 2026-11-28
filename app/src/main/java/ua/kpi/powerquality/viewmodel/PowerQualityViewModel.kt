package ua.kpi.powerquality.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.powerquality.core.MeasurementDraft
import ua.kpi.powerquality.core.MeasurementValidationResult
import ua.kpi.powerquality.core.PowerQualityAnalyzer
import ua.kpi.powerquality.core.PowerQualitySample
import ua.kpi.powerquality.data.local.PowerQualityMeasurement
import ua.kpi.powerquality.data.energy.EnergyObject
import ua.kpi.powerquality.data.energy.EnergyObjectCatalog
import ua.kpi.powerquality.data.energy.EnergyObjectFiltering
import ua.kpi.powerquality.data.energy.EnergyObjectSort
import ua.kpi.powerquality.data.energy.EnergyObjectStatusFilter
import ua.kpi.powerquality.data.energy.EnergyObjectType
import ua.kpi.powerquality.data.flow.EnergyTelemetryDataSource
import ua.kpi.powerquality.data.network.NetworkErrorHandler
import ua.kpi.powerquality.data.repository.PowerQualityRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Стани серверної авторизації. */
sealed interface AuthState {
    data object Idle : AuthState
    data object Loading : AuthState
    data class Authenticated(
        val displayName: String,
        val username: String,
        val role: String
    ) : AuthState
    data class Error(val message: String) : AuthState
}

/** Стани виконання операцій із Room, які відображає інтерфейс. */
sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data class Saved(val measurementId: Long) : SaveState
    data class Error(val message: String) : SaveState
}

enum class MeasurementFilter(val label: String) {
    ALL("Усі"),
    GOOD("У нормі"),
    WARNING("Потрібна увага"),
    CRITICAL("Відхилення")
}

enum class MeasurementSort(val label: String) {
    NEWEST("Спочатку нові"),
    OLDEST("Спочатку старі"),
    HIGHEST_THD("THD: від більшого")
}

/** ViewModel координує авторизацію, Repository, Room і стани Compose UI через StateFlow. */
data class LiveTelemetryUiState(
    val latest: PowerQualitySample? = null,
    val isRunning: Boolean = false,
    val message: String = "Потік очікує запуску"
)

/** ViewModel координує авторизацію, Room, Flow/Coroutines та стан динамічних енергетичних об'єктів. */
class PowerQualityViewModel(
    private val repository: PowerQualityRepository,
    private val telemetryDataSource: EnergyTelemetryDataSource = EnergyTelemetryDataSource()
) : ViewModel() {
    private val _filter = MutableStateFlow(MeasurementFilter.ALL)
    private val _sort = MutableStateFlow(MeasurementSort.NEWEST)
    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    private val _refreshMessage = MutableStateFlow<String?>(null)
    private val _isRemoteLoading = MutableStateFlow(false)
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    private val _liveTelemetry = MutableStateFlow(LiveTelemetryUiState())
    private var telemetryJob: Job? = null

    // Джерело для списку енергетичних об'єктів. Дані навчальні та можуть оновлюватися незалежно від UI.
    private val _energyObjects = MutableStateFlow(EnergyObjectCatalog.demoObjects)
    private val _energySearchQuery = MutableStateFlow("")
    private val _energyTypeFilter = MutableStateFlow(EnergyObjectType.ALL)
    private val _energyStatusFilter = MutableStateFlow(EnergyObjectStatusFilter.ALL)
    private val _energySort = MutableStateFlow(EnergyObjectSort.NAME)
    private val _selectedEnergyObjectId = MutableStateFlow<Long?>(null)

    val isRemoteLoading: StateFlow<Boolean> = _isRemoteLoading
    val authState: StateFlow<AuthState> = _authState
    val liveTelemetry: StateFlow<LiveTelemetryUiState> = _liveTelemetry
    val energySearchQuery: StateFlow<String> = _energySearchQuery
    val energyTypeFilter: StateFlow<EnergyObjectType> = _energyTypeFilter
    val energyStatusFilter: StateFlow<EnergyObjectStatusFilter> = _energyStatusFilter
    val energySort: StateFlow<EnergyObjectSort> = _energySort
    val selectedEnergyObjectId: StateFlow<Long?> = _selectedEnergyObjectId
    val saveState: StateFlow<SaveState> = _saveState
    val refreshMessage: StateFlow<String?> = _refreshMessage
    val selectedFilter: StateFlow<MeasurementFilter> = _filter
    val selectedSort: StateFlow<MeasurementSort> = _sort

    val measurements: StateFlow<List<PowerQualityMeasurement>> = repository.observeMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visibleMeasurements: StateFlow<List<PowerQualityMeasurement>> = combine(
        measurements, _filter, _sort
    ) { items, filter, sort ->
        val filtered = when (filter) {
            MeasurementFilter.ALL -> items
            MeasurementFilter.GOOD -> items.filter { it.qualityStatus == "GOOD" }
            MeasurementFilter.WARNING -> items.filter { it.qualityStatus == "WARNING" }
            MeasurementFilter.CRITICAL -> items.filter { it.qualityStatus == "CRITICAL" }
        }
        when (sort) {
            MeasurementSort.NEWEST -> filtered.sortedByDescending { it.measuredAt }
            MeasurementSort.OLDEST -> filtered.sortedBy { it.measuredAt }
            MeasurementSort.HIGHEST_THD -> filtered.sortedByDescending { it.thd }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * П'ять потоків об'єднуються через combine. Пошук, фільтри й сортування
     * перераховуються автоматично, коли змінюється будь-який керувальний StateFlow.
     */
    val visibleEnergyObjects: StateFlow<List<EnergyObject>> = combine(
        _energyObjects,
        _energySearchQuery,
        _energyTypeFilter,
        _energyStatusFilter,
        _energySort
    ) { objects, query, typeFilter, statusFilter, sort ->
        EnergyObjectFiltering.apply(objects, query, typeFilter, statusFilter, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EnergyObjectCatalog.demoObjects)

    init {
        // Перший демонстраційний запис забезпечує непорожню панель після першого запуску.
        viewModelScope.launch {
            if (repository.count() == 0) repository.add(createDemoEntity())
        }
    }

    /** Виконує серверний вхід, після якого Repository перевіряє JWT через /auth/me. */
    fun login(username: String, password: String) {
        if (_authState.value == AuthState.Loading) return

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val user = repository.login(username, password)
                val name = listOfNotNull(user.firstName, user.lastName)
                    .joinToString(" ").ifBlank { user.username }
                _authState.value = AuthState.Authenticated(
                    displayName = name,
                    username = user.username,
                    role = user.role ?: "user"
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _authState.value = AuthState.Error(NetworkErrorHandler.userMessage(error))
            }
        }
    }

    fun clearAuthState() {
        if (_authState.value !is AuthState.Loading) _authState.value = AuthState.Idle
    }

    fun logout() {
        stopLiveTelemetry()
        // Одразу змінюємо UI-стан, щоб не допустити повторної навігації на Dashboard.
        _authState.value = AuthState.Idle
        viewModelScope.launch {
            runCatching { repository.logout() }
                .onFailure { _refreshMessage.value = "Не вдалося очистити локальну сесію: ${it.message}" }
        }
    }

    /** Запускає холодний Flow у viewModelScope. collect перетворює його на гарячий UI-стан. */
    fun startLiveTelemetry() {
        if (telemetryJob?.isActive == true) return
        _liveTelemetry.update { it.copy(isRunning = true, message = "Підключення до потоку вимірювань…") }
        telemetryJob = viewModelScope.launch {
            telemetryDataSource.observeSamples()
                .retryWhen { cause, attempt ->
                    if (attempt < 2) {
                        _liveTelemetry.update {
                            it.copy(message = "Тимчасовий збій потоку. Повторна спроба ${attempt + 1}/2…")
                        }
                        delay(1_500L * (attempt + 1))
                        true
                    } else {
                        false
                    }
                }
                .catch { error ->
                    _liveTelemetry.update {
                        it.copy(isRunning = false, message = "Потік зупинено: ${error.localizedMessage ?: "помилка джерела даних"}")
                    }
                }
                .collect { sample ->
                    _liveTelemetry.update {
                        it.copy(latest = sample, isRunning = true, message = "Нові значення надходять кожні 2,5 секунди")
                    }
                }
            _liveTelemetry.update { it.copy(isRunning = false) }
        }
    }

    /** Скасовує корутину та припиняє отримання нових вимірювань. */
    fun stopLiveTelemetry() {
        telemetryJob?.cancel()
        telemetryJob = null
        _liveTelemetry.update { it.copy(isRunning = false, message = "Потік призупинено користувачем") }
    }

    fun setEnergySearchQuery(query: String) { _energySearchQuery.value = query }
    fun setEnergyTypeFilter(filter: EnergyObjectType) { _energyTypeFilter.value = filter }
    fun setEnergyStatusFilter(filter: EnergyObjectStatusFilter) { _energyStatusFilter.value = filter }
    fun setEnergySort(sort: EnergyObjectSort) { _energySort.value = sort }
    fun selectEnergyObject(id: Long?) { _selectedEnergyObjectId.value = id }

    /** Дозволяє оновити демо-каталог; StateFlow сповістить екран і мапу про зміну даних. */
    fun replaceEnergyObjects(objects: List<EnergyObject>) {
        _energyObjects.value = objects
    }

    fun setFilter(filter: MeasurementFilter) { _filter.value = filter }
    fun setSort(sort: MeasurementSort) { _sort.value = sort }
    fun clearSaveState() { _saveState.value = SaveState.Idle }
    fun clearRefreshMessage() { _refreshMessage.value = null }

    /** Отримує список із REST API після перевірки JWT і синхронізує його з Room. */
    fun refreshFromRemote() {
        if (_isRemoteLoading.value) return

        viewModelScope.launch {
            _isRemoteLoading.value = true
            _refreshMessage.value = null
            try {
                val count = repository.refreshFromRemote()
                _refreshMessage.value = "Із сервера завантажено $count вимірювань. Дані збережено в Room."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _refreshMessage.value = "Не вдалося завантажити дані: ${NetworkErrorHandler.userMessage(error)}"
            } finally {
                _isRemoteLoading.value = false
            }
        }
    }

    suspend fun getMeasurement(id: Long): PowerQualityMeasurement? = repository.getMeasurement(id)

    /** Створює новий демонстраційний запис і зберігає його в Room. */
    fun refreshDemoMeasurement() {
        viewModelScope.launch {
            try {
                repository.add(createDemoEntity())
                _refreshMessage.value = "Демонстраційне вимірювання збережено в історії."
            } catch (error: Exception) {
                _refreshMessage.value = "Не вдалося зберегти вимірювання: ${error.message ?: "невідома помилка"}"
            }
        }
    }

    /** Перевіряє поля та додає або оновлює вимірювання. */
    fun saveMeasurement(draft: MeasurementDraft, measurementId: Long? = null) {
        when (val result = ua.kpi.powerquality.core.MeasurementValidator.validate(draft)) {
            is MeasurementValidationResult.Invalid -> {
                _saveState.value = SaveState.Error("${result.field}: ${result.message}")
            }
            is MeasurementValidationResult.Valid -> viewModelScope.launch {
                _saveState.value = SaveState.Saving
                try {
                    val values = result.value
                    val sample = PowerQualitySample(
                        voltage = values.voltage,
                        frequency = values.frequency,
                        thd = values.thd,
                        powerFactor = values.powerFactor,
                        current = values.current,
                        activePower = values.activePower,
                        measuredAt = formattedNow()
                    )
                    val entity = PowerQualityMeasurement(
                        id = measurementId ?: 0L,
                        voltage = sample.voltage,
                        frequency = sample.frequency,
                        thd = sample.thd,
                        powerFactor = sample.powerFactor,
                        current = sample.current,
                        activePower = sample.activePower,
                        qualityStatus = PowerQualityAnalyzer.evaluate(sample).name,
                        measuredAt = System.currentTimeMillis(),
                        note = values.note
                    )
                    val savedId = if (measurementId == null) repository.add(entity) else {
                        repository.update(entity)
                        measurementId
                    }
                    _saveState.value = SaveState.Saved(savedId)
                } catch (error: Exception) {
                    _saveState.value = SaveState.Error(
                        "Помилка локального збереження: ${error.message ?: "невідома помилка"}"
                    )
                }
            }
        }
    }

    /** Видаляє рядок історії через DAO/Repository. */
    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            runCatching { repository.delete(id) }
                .onSuccess { _refreshMessage.value = "Запис видалено з історії." }
                .onFailure { _refreshMessage.value = "Не вдалося видалити запис: ${it.message}" }
        }
    }

    private fun createDemoEntity(): PowerQualityMeasurement {
        val sample = PowerQualityAnalyzer.generateDemoSample()
        return PowerQualityMeasurement(
            voltage = sample.voltage,
            frequency = sample.frequency,
            thd = sample.thd,
            powerFactor = sample.powerFactor,
            current = sample.current,
            activePower = sample.activePower,
            qualityStatus = PowerQualityAnalyzer.evaluate(sample).name,
            measuredAt = System.currentTimeMillis(),
            note = "Автоматичне демонстраційне вимірювання"
        )
    }

    private fun formattedNow(): String =
        SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.forLanguageTag("uk-UA")).format(Date())
}
