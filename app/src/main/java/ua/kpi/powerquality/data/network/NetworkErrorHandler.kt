package ua.kpi.powerquality.data.network

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import retrofit2.HttpException

/** Єдине місце перетворення мережевих винятків на зрозумілі повідомлення для користувача. */
object NetworkErrorHandler {
    fun userMessage(error: Throwable): String = when (error) {
        is SocketTimeoutException -> "Час очікування відповіді сервера вичерпано. Спробуйте ще раз."
        is UnknownHostException -> "Не вдалося знайти сервер. Перевірте підключення до інтернету."
        is ConnectException -> "Не вдалося встановити з'єднання із сервером."
        is HttpException -> when (error.code()) {
            400 -> "Сервер відхилив запит. Перевірте введені дані."
            401 -> "Сесія недійсна або завершилася. Увійдіть знову."
            403 -> "Сервер заборонив доступ до ресурсу."
            404 -> "Запитаний ресурс не знайдено."
            408 -> "Сервер не встиг обробити запит. Спробуйте ще раз."
            429 -> "Забагато запитів. Зачекайте та спробуйте знову."
            in 500..599 -> "На сервері сталася помилка (${error.code()}). Спробуйте пізніше."
            else -> "Помилка HTTP ${error.code()}."
        }
        is IOException -> "Помилка мережі. Перевірте підключення та повторіть спробу."
        else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Сталася невідома помилка."
    }
}
