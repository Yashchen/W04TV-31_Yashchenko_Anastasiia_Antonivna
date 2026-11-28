package ua.kpi.powerquality.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ua.kpi.powerquality.core.PowerQualitySample
import ua.kpi.powerquality.core.QualityStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Entity Room: один рядок історії відповідає одному набору показників мережі. */
@Entity(
    tableName = "power_quality_measurements",
    indices = [Index(value = ["measuredAt"])]
)
data class PowerQualityMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voltage: Double,
    val frequency: Double,
    val thd: Double,
    val powerFactor: Double,
    val current: Double,
    val activePower: Double,
    val qualityStatus: String,
    val measuredAt: Long,
    val note: String = ""
) {
    fun status(): QualityStatus = runCatching { QualityStatus.valueOf(qualityStatus) }
        .getOrDefault(QualityStatus.WARNING)

    fun formattedDate(): String = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale("uk", "UA"))
        .format(Date(measuredAt))

    fun toSample(): PowerQualitySample = PowerQualitySample(
        voltage = voltage,
        frequency = frequency,
        thd = thd,
        powerFactor = powerFactor,
        current = current,
        activePower = activePower,
        measuredAt = formattedDate()
    )
}
