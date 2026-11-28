package ua.kpi.powerquality.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.powerquality.data.local.PowerQualityMeasurement
import ua.kpi.powerquality.viewmodel.MeasurementFilter
import ua.kpi.powerquality.viewmodel.MeasurementSort

@Composable
fun HistoryScreen(
    measurements: List<PowerQualityMeasurement>,
    selectedFilter: MeasurementFilter,
    selectedSort: MeasurementSort,
    isRemoteLoading: Boolean,
    refreshMessage: String?,
    onFilterChange: (MeasurementFilter) -> Unit,
    onSortChange: (MeasurementSort) -> Unit,
    onRefresh: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("← Назад") }
            TextButton(onClick = onAdd) { Text("+ Додати") }
        }
        Text("Історія вимірювань", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Локальні записи зберігаються в Room Database. Дані сервера синхронізуються після авторизації.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onRefresh,
            enabled = !isRemoteLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isRemoteLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.size(10.dp))
                Text("Завантаження з сервера…")
            } else {
                Text("Завантажити вимірювання з сервера")
            }
        }
        if (!refreshMessage.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                refreshMessage,
                color = if (refreshMessage.startsWith("Не вдалося")) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MeasurementFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box {
            OutlinedButton(onClick = { sortMenuExpanded = true }) {
                Text("Сортування: ${selectedSort.label}")
            }
            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                MeasurementSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.label) },
                        onClick = { onSortChange(sort); sortMenuExpanded = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (measurements.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("За вибраним фільтром записів немає.", modifier = Modifier.padding(16.dp))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                measurements.forEach { item ->
                    MeasurementHistoryCard(
                        measurement = item,
                        onEdit = { onEdit(item.id) },
                        onDelete = { onDelete(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasurementHistoryCard(
    measurement: PowerQualityMeasurement,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (measurement.status()) {
        ua.kpi.powerquality.core.QualityStatus.GOOD -> MaterialTheme.colorScheme.primary
        ua.kpi.powerquality.core.QualityStatus.WARNING -> androidx.compose.ui.graphics.Color(0xFFFFB74D)
        ua.kpi.powerquality.core.QualityStatus.CRITICAL -> MaterialTheme.colorScheme.error
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(measurement.formattedDate(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(measurement.status().title, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "U ${measurement.voltage.f(1)} В • f ${measurement.frequency.f(2)} Гц • THD ${measurement.thd.f(2)} %",
                fontSize = 12.sp
            )
            Text(
                "cos φ ${measurement.powerFactor.f(2)} • I ${measurement.current.f(2)} А • P ${measurement.activePower.f(0)} Вт",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (measurement.note.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(measurement.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onEdit) { Text("Редагувати") }
                TextButton(onClick = onDelete) { Text("Видалити", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

private fun Double.f(digits: Int): String =
    String.format(java.util.Locale.US, "% .${digits}f", this).trim()
