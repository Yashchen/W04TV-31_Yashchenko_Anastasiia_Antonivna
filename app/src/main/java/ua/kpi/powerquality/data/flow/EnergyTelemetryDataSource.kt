package ua.kpi.powerquality.data.flow

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import ua.kpi.powerquality.core.PowerQualityAnalyzer
import ua.kpi.powerquality.core.PowerQualitySample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Джерело двох незалежних демонстраційних каналів вимірювання.
 * Перший канал моделює основний вимірювач U, THD, cos φ, I та P,
 * другий — окремий частотомір. combine() об'єднує їх у повний зразок.
 * Потоки холодні: генерація починається лише після collect() у ViewModel.
 */
class EnergyTelemetryDataSource {
    fun observeSamples(intervalMillis: Long = 2_500L): Flow<PowerQualitySample> {
        val mainMeterFlow = flow {
            while (true) {
                delay(intervalMillis)
                emit(PowerQualityAnalyzer.generateDemoSample())
            }
        }

        val frequencyMeterFlow = flow {
            while (true) {
                delay(intervalMillis)
                emit(Random.nextDouble(49.7, 50.3))
            }
        }

        return combine(mainMeterFlow, frequencyMeterFlow) { sample, frequency ->
            // Об'єднуємо показники двох умовних сенсорів в одну модель вимірювання.
            sample.copy(frequency = frequency)
        }
            // map додає актуальну часову мітку до кожного елемента потоку.
            .map { sample ->
                sample.copy(
                    measuredAt = SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("uk-UA"))
                        .format(Date())
                )
            }
            // filter пропускає лише значення в межах навчальної перевірки вводу.
            .filter { sample ->
                sample.voltage in 180.0..260.0 &&
                    sample.frequency in 45.0..55.0 &&
                    sample.thd in 0.0..100.0 &&
                    sample.powerFactor in 0.0..1.0
            }
            .distinctUntilChanged { old, new ->
                old.voltage == new.voltage &&
                    old.frequency == new.frequency &&
                    old.thd == new.thd
            }
            // Генерація й трансформація потоків виконуються поза головним UI-потоком.
            .flowOn(Dispatchers.Default)
    }
}
