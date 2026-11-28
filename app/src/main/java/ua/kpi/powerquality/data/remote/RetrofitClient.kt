package ua.kpi.powerquality.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ua.kpi.powerquality.data.local.TokenStorage
import java.util.concurrent.TimeUnit

/** Створює Retrofit-клієнт з JWT Interceptor та тайм-аутами. */
object RetrofitClient {
    private const val BASE_URL = "https://dummyjson.com/"

    fun createApi(tokenStorage: TokenStorage): PowerQualityApi {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PowerQualityApi::class.java)
    }
}
