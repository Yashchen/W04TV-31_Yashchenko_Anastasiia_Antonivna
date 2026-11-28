package ua.kpi.powerquality.core

import kotlin.random.Random

/** Навчальна модель вимірювань системи контролю якості електроенергії. */
data class PowerQualitySample(
    val voltage: Double,
    val frequency: Double,
    val thd: Double,
    val powerFactor: Double,
    val current: Double,
    val activePower: Double,
    val measuredAt: String
)

enum class QualityStatus(val title: String, val description: String) {
    GOOD("У нормі", "Основні показники перебувають у заданих навчальних межах."),
    WARNING("Потрібна увага", "Один або кілька показників наблизилися до граничних значень."),
    CRITICAL("Відхилення", "Виявлено суттєве відхилення одного або кількох показників.")
}

/** Розрахункова логіка відокремлена від UI для повторного використання та тестування. */
object PowerQualityAnalyzer {
    const val NOMINAL_VOLTAGE = 230.0
    const val NOMINAL_FREQUENCY = 50.0

    /** Навчальні пороги для демонстрації. Вони не є нормативною оцінкою відповідності. */
    fun evaluate(sample: PowerQualitySample): QualityStatus {
        val critical = sample.voltage !in 207.0..253.0 ||
            sample.frequency !in 49.5..50.5 ||
            sample.thd > 8.0 ||
            sample.powerFactor < 0.80

        if (critical) return QualityStatus.CRITICAL

        val warning = sample.voltage !in 218.5..241.5 ||
            sample.frequency !in 49.8..50.2 ||
            sample.thd > 5.0 ||
            sample.powerFactor < 0.90

        return if (warning) QualityStatus.WARNING else QualityStatus.GOOD
    }

    fun voltageDeviationPercent(voltage: Double): Double =
        ((voltage - NOMINAL_VOLTAGE) / NOMINAL_VOLTAGE) * 100.0

    /** Генерує демонстраційний набір, який імітує показники вимірювального пристрою. */
    fun generateDemoSample(random: Random = Random.Default): PowerQualitySample {
        val voltage = random.nextDouble(215.0, 246.0)
        val frequency = random.nextDouble(49.72, 50.28)
        val thd = random.nextDouble(1.4, 6.8)
        val powerFactor = random.nextDouble(0.84, 0.99)
        val current = random.nextDouble(2.5, 12.0)
        val activePower = voltage * current * powerFactor

        return PowerQualitySample(
            voltage = voltage,
            frequency = frequency,
            thd = thd,
            powerFactor = powerFactor,
            current = current,
            activePower = activePower,
            measuredAt = "Демонстраційне вимірювання"
        )
    }
}

/** Значення, введені користувачем у форму ручного додавання вимірювання. */
data class MeasurementDraft(
    val voltage: String,
    val frequency: String,
    val thd: String,
    val powerFactor: String,
    val current: String,
    val note: String = ""
)

/** Нормалізовані та перевірені числові значення форми. */
data class ValidatedMeasurement(
    val voltage: Double,
    val frequency: Double,
    val thd: Double,
    val powerFactor: Double,
    val current: Double,
    val activePower: Double,
    val note: String
)

sealed interface MeasurementValidationResult {
    data class Valid(val value: ValidatedMeasurement) : MeasurementValidationResult
    data class Invalid(val field: String, val message: String) : MeasurementValidationResult
}

/**
 * Централізована валідація введених енергетичних параметрів.
 * Межі є демонстраційними навчальними обмеженнями, а не нормативним висновком.
 */
object MeasurementValidator {
    fun validate(draft: MeasurementDraft): MeasurementValidationResult {
        fun parse(label: String, raw: String, range: ClosedFloatingPointRange<Double>): Pair<Double?, MeasurementValidationResult?> {
            val normalized = raw.trim().replace(',', '.')
            val value = normalized.toDoubleOrNull()
                ?: return null to MeasurementValidationResult.Invalid(label, "Введіть числове значення.")
            if (value !in range) {
                return null to MeasurementValidationResult.Invalid(
                    label,
                    "Допустиме навчальне значення: ${range.start}–${range.endInclusive}."
                )
            }
            return value to null
        }

        val (voltage, voltageError) = parse("Напруга", draft.voltage, 180.0..260.0)
        if (voltageError != null) return voltageError

        val (frequency, frequencyError) = parse("Частота", draft.frequency, 45.0..55.0)
        if (frequencyError != null) return frequencyError

        val (thd, thdError) = parse("THD", draft.thd, 0.0..100.0)
        if (thdError != null) return thdError

        val (powerFactor, powerFactorError) = parse("cos φ", draft.powerFactor, 0.0..1.0)
        if (powerFactorError != null) return powerFactorError

        val (current, currentError) = parse("Струм", draft.current, 0.0..1000.0)
        if (currentError != null) return currentError
        if (current == 0.0) {
            return MeasurementValidationResult.Invalid("Струм", "Струм має бути більшим за нуль.")
        }

        return MeasurementValidationResult.Valid(
            ValidatedMeasurement(
                voltage = requireNotNull(voltage),
                frequency = requireNotNull(frequency),
                thd = requireNotNull(thd),
                powerFactor = requireNotNull(powerFactor),
                current = requireNotNull(current),
                activePower = requireNotNull(voltage) * requireNotNull(current) * requireNotNull(powerFactor),
                note = draft.note.trim()
            )
        )
    }
}
