package ua.kpi.powerquality.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import ua.kpi.powerquality.data.local.TokenStorage

/** Додає JWT у заголовок Authorization для запитів після входу. */
class AuthInterceptor(
    private val tokenStorage: TokenStorage
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath
        val isPublicAuthRequest = path.endsWith("/auth/login") || path.endsWith("/auth/refresh")

        val token = if (isPublicAuthRequest) {
            null
        } else {
            runBlocking(Dispatchers.IO) { tokenStorage.getAccessToken() }
        }

        val request = originalRequest.newBuilder().apply {
            if (!token.isNullOrBlank()) {
                header("Authorization", "Bearer $token")
            }
        }.build()

        return chain.proceed(request)
    }
}
