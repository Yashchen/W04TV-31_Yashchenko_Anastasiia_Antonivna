package ua.kpi.powerquality.data.remote

/** Віддалене джерело даних: вимірювання, вхід, профіль і оновлення токена. */
class RemoteDataSource(
    private val api: PowerQualityApi
) {
    suspend fun login(username: String, password: String): LoginResponse =
        api.login(LoginRequest(username = username, password = password))

    suspend fun getCurrentUser(): AuthUserDto = api.getCurrentUser()

    suspend fun refreshToken(refreshToken: String): RefreshTokenResponse =
        api.refreshToken(RefreshTokenRequest(refreshToken = refreshToken))

    suspend fun getMeasurements(): List<RemoteMeasurementDto> =
        api.getMeasurements().measurements
}
