package ua.kpi.powerquality.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PowerQualityTest {
    private fun sample(
        voltage: Double = 230.0,
        frequency: Double = 50.0,
        thd: Double = 2.0,
        powerFactor: Double = 0.95,
        current: Double = 5.0
    ) = PowerQualitySample(
        voltage, frequency, thd, powerFactor, current,
        voltage * current * powerFactor,
        "Тестове вимірювання"
    )

    @Test fun normalSampleIsGood() {
        assertEquals(QualityStatus.GOOD, PowerQualityAnalyzer.evaluate(sample()))
    }

    @Test fun highThdProducesWarning() {
        assertEquals(QualityStatus.WARNING, PowerQualityAnalyzer.evaluate(sample(thd = 6.0)))
    }

    @Test fun outOfRangeVoltageProducesCriticalStatus() {
        assertEquals(QualityStatus.CRITICAL, PowerQualityAnalyzer.evaluate(sample(voltage = 270.0)))
    }

    @Test fun voltageDeviationIsCalculated() {
        assertEquals(10.0, PowerQualityAnalyzer.voltageDeviationPercent(253.0), 0.0001)
    }

    @Test fun validMeasurementDraftIsAccepted() {
        val result = MeasurementValidator.validate(
            MeasurementDraft("230", "50", "2.5", "0.95", "5", "Тест")
        )
        assertIs<MeasurementValidationResult.Valid>(result)
        assertEquals(1092.5, result.value.activePower, 0.001)
    }

    @Test fun invalidPowerFactorIsRejected() {
        val result = MeasurementValidator.validate(
            MeasurementDraft("230", "50", "2.5", "1.5", "5")
        )
        assertIs<MeasurementValidationResult.Invalid>(result)
        assertEquals("cos φ", result.field)
    }
}
