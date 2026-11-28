package ua.kpi.powerquality.data.remote

/** Дані для входу в тестовий REST API DummyJSON. */
data class LoginRequest(
    val username: String,
    val password: String,
    val expiresInMins: Int = 60
)

/** Відповідь сервера з JWT access та refresh токенами. */
data class LoginResponse(
    val id: Long,
    val username: String,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val accessToken: String,
    val refreshToken: String
)

/** Профіль, отриманий із захищеного endpoint /auth/me. */
data class AuthUserDto(
    val id: Long,
    val username: String,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val role: String? = null
)

data class RefreshTokenRequest(
    val refreshToken: String,
    val expiresInMins: Int = 60
)

data class RefreshTokenResponse(
    val accessToken: String,
    val refreshToken: String
)
