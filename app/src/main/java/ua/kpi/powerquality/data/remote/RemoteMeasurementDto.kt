
package ua.kpi.powerquality.data.remote

/**
 * DTO-модель для отримання вимірювань із REST API.
 * Поля відповідають JSON-відповіді сервера.
 */
data class RemoteMeasurementDto(
    val id: Long,
    val voltage: Double,
    val frequency: Double,
    val thd: Double,
    val powerFactor: Double,
    val current: Double,
    val activePower: Double,
    val qualityStatus: String,
    val measuredAt: Long,
    val note: String? = null
)

/**
 * Об'єкт-відповідь API зі списком вимірювань.
 */
data class RemoteMeasurementsResponse(
    val measurements: List<RemoteMeasurementDto>
)
