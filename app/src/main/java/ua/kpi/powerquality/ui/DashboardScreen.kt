package ua.kpi.powerquality.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.powerquality.core.QualityStatus
import ua.kpi.powerquality.core.PowerQualityAnalyzer
import ua.kpi.powerquality.viewmodel.LiveTelemetryUiState
import ua.kpi.powerquality.data.local.PowerQualityMeasurement

/** Головна панель показує останній запис Room та історію динаміки THD. */
@Composable
fun DashboardScreen(
    measurements: List<PowerQualityMeasurement>,
    accountLabel: String?,
    refreshMessage: String?,
    onRefresh: () -> Unit,
    onAddMeasurement: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenEnergyObjects: () -> Unit,
    liveTelemetryState: LiveTelemetryUiState,
    onStartLiveTelemetry: () -> Unit,
    onStopLiveTelemetry: () -> Unit,
    onSignOut: () -> Unit
) {
    val latest = measurements.firstOrNull()
    val chartValues = measurements.take(12).asReversed().map { it.thd.toFloat() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background).padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("POWER QUALITY", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Моніторинг мережі", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onSignOut) { Text("Вийти") }
        }
        Spacer(Modifier.height(6.dp))
        Text("Варіант 20 • Система контролю якості електроенергії", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        if (!accountLabel.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Серверна сесія: $accountLabel", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))

        if (latest == null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("Поки немає вимірювань. Додайте перший запис.", modifier = Modifier.padding(18.dp))
            }
        } else {
            StatusCard(latest.status())
            Spacer(Modifier.height(16.dp))
            Text("Основні показники", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Напруга", latest.voltage.format(1), "В", "Номінал: 230 В", Modifier.weight(1f))
                MetricCard("Частота", latest.frequency.format(2), "Гц", "Номінал: 50 Гц", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("THD", latest.thd.format(2), "%", "Гармонічні спотворення", Modifier.weight(1f))
                MetricCard("cos φ", latest.powerFactor.format(2), "", "Коефіцієнт потужності", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("Струм", latest.current.format(2), "А", "Діюче значення", Modifier.weight(1f))
                MetricCard("Активна потужність", latest.activePower.format(0), "Вт", "P = U × I × cos φ", Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Text("Останнє вимірювання: ${latest.formattedDate()}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        Spacer(Modifier.height(18.dp))
        Text("Динаміка THD", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Останні вимірювання з локальної бази", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                ThdChart(chartValues)
                Spacer(Modifier.height(8.dp))
                Text("Усього записів в історії: ${measurements.size}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Асинхронний потік вимірювань", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text("Flow + Coroutines", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                val live = liveTelemetryState.latest
                if (live == null) {
                    Text("Натисніть «Запустити потік», щоб отримувати нові демонстраційні вимірювання.", fontSize = 12.sp)
                } else {
                    val liveStatus = PowerQualityAnalyzer.evaluate(live)
                    Text(
                        "U ${live.voltage.format(1)} В • f ${live.frequency.format(2)} Гц • THD ${live.thd.format(2)} %",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Text(
                        "cos φ ${live.powerFactor.format(2)} • I ${live.current.format(2)} А • P ${live.activePower.format(0)} Вт",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                    Text(
                        "Стан: ${liveStatus.title} • оновлено ${live.measuredAt}",
                        color = when (liveStatus) {
                            QualityStatus.GOOD -> MaterialTheme.colorScheme.primary
                            QualityStatus.WARNING -> androidx.compose.ui.graphics.Color(0xFFE6A23C)
                            QualityStatus.CRITICAL -> MaterialTheme.colorScheme.error
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(liveTelemetryState.message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                if (liveTelemetryState.isRunning) {
                    OutlinedButton(onClick = onStopLiveTelemetry, modifier = Modifier.fillMaxWidth()) {
                        Text("Призупинити потік")
                    }
                } else {
                    Button(onClick = onStartLiveTelemetry, modifier = Modifier.fillMaxWidth()) {
                        Text("Запустити потік Flow")
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenEnergyObjects, modifier = Modifier.fillMaxWidth()) {
            Text("Енергетичні об'єкти та GPS-мапа")
        }

        Spacer(Modifier.height(14.dp))
        Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
            Text("Оновити демонстраційне вимірювання")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onAddMeasurement, modifier = Modifier.fillMaxWidth()) {
            Text("Додати вимірювання вручну")
        }
        TextButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
            Text("Відкрити історію вимірювань")
        }
        if (!refreshMessage.isNullOrBlank()) {
            Text(refreshMessage, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Примітка: значення є навчальною симуляцією. Вони не надходять із реального вимірювального обладнання та не можуть використовуватися для нормативного висновку.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun StatusCard(status: QualityStatus) {
    val color = when (status) {
        QualityStatus.GOOD -> MaterialTheme.colorScheme.primary
        QualityStatus.WARNING -> androidx.compose.ui.graphics.Color(0xFFFFC66D)
        QualityStatus.CRITICAL -> MaterialTheme.colorScheme.error
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(Modifier.size(14.dp)) { drawCircle(color = color) }
            Spacer(Modifier.size(12.dp))
            Column {
                Text("Стан системи: ${status.title}", fontWeight = FontWeight.Bold, color = color)
                Text(status.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, unit: String, caption: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                if (unit.isNotBlank()) Text(" $unit", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(5.dp))
            Text(caption, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

/** Лінійний графік на Canvas; значення беруться з Room Flow через ViewModel. */
@Composable
private fun ThdChart(values: List<Float>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    Canvas(modifier = Modifier.fillMaxWidth().height(128.dp)) {
        val left = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 8.dp.toPx()
        repeat(3) { index ->
            val y = top + (bottom - top) * index / 2f
            drawLine(guideColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
        }
        if (values.size > 1) {
            val maxValue = maxOf(8f, values.maxOrNull() ?: 8f)
            val points = values.mapIndexed { index, value ->
                val x = left + (right - left) * index / (values.size - 1).toFloat()
                val y = bottom - (value / maxValue) * (bottom - top)
                Offset(x, y)
            }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { drawCircle(color = lineColor, radius = 4.dp.toPx(), center = it) }
        }
    }
}

private fun Double.format(digits: Int): String = String.format(java.util.Locale.US, "% .${digits}f", this).trim()
