package ua.kpi.powerquality.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** REST API для вимірювань та тестової JWT-авторизації. */
interface PowerQualityApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("auth/me")
    suspend fun getCurrentUser(): AuthUserDto

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): RefreshTokenResponse

    @GET("c/62b4-02fa-4846-ad40")
    suspend fun getMeasurements(): RemoteMeasurementsResponse
}
