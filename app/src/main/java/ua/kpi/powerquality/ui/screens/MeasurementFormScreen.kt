package ua.kpi.powerquality.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import ua.kpi.powerquality.ui.blackFormFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.powerquality.core.MeasurementDraft
import ua.kpi.powerquality.viewmodel.PowerQualityViewModel
import ua.kpi.powerquality.viewmodel.SaveState

@Composable
fun MeasurementFormScreen(
    viewModel: PowerQualityViewModel,
    measurementId: Long?,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    var voltage by rememberSaveable { mutableStateOf("") }
    var frequency by rememberSaveable { mutableStateOf("") }
    var thd by rememberSaveable { mutableStateOf("") }
    var powerFactor by rememberSaveable { mutableStateOf("") }
    var current by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var loadError by rememberSaveable { mutableStateOf("") }
    val saveState by viewModel.saveState.collectAsState()

    LaunchedEffect(measurementId) {
        viewModel.clearSaveState()
        if (measurementId != null) {
            val existing = viewModel.getMeasurement(measurementId)
            if (existing == null) {
                loadError = "Запис не знайдено. Можливо, його вже видалено."
            } else {
                voltage = existing.voltage.toString()
                frequency = existing.frequency.toString()
                thd = existing.thd.toString()
                powerFactor = existing.powerFactor.toString()
                current = existing.current.toString()
                note = existing.note
            }
        }
    }

    LaunchedEffect(saveState) {
        if (saveState is SaveState.Saved) {
            viewModel.clearSaveState()
            onSaved()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (measurementId == null) "Нове вимірювання" else "Редагування вимірювання",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text("Варіант 20 • Система контролю якості електроенергії", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))

        MeasurementField("Напруга, В", voltage, { voltage = it }, "Навчальний діапазон: 180–260 В")
        MeasurementField("Частота, Гц", frequency, { frequency = it }, "Навчальний діапазон: 45–55 Гц")
        MeasurementField("THD, %", thd, { thd = it }, "Допустиме значення: 0–100 %")
        MeasurementField("Коефіцієнт потужності cos φ", powerFactor, { powerFactor = it }, "Допустиме значення: 0–1")
        MeasurementField("Струм, А", current, { current = it }, "Значення має бути більшим за 0 А")
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = note,
            onValueChange = { note = it },
            label = { Text("Примітка (необов’язково)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Spacer(Modifier.height(16.dp))

        when (saveState) {
            SaveState.Idle -> Unit
            SaveState.Saving -> CircularProgressIndicator()
            is SaveState.Saved -> Unit
            is SaveState.Error -> Text(
                (saveState as SaveState.Error).message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp
            )
        }
        if (loadError.isNotBlank()) Text(loadError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)

        Button(
            onClick = {
                viewModel.saveMeasurement(
                    MeasurementDraft(voltage, frequency, thd, powerFactor, current, note),
                    measurementId
                )
            },
            enabled = saveState !is SaveState.Saving && loadError.isBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (measurementId == null) "Зберегти вимірювання" else "Оновити запис") }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Скасувати") }
        Spacer(Modifier.height(8.dp))
        Text(
            "Після збереження статус якості розраховується автоматично, а запис потрапляє до локальної Room Database.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun MeasurementField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String
) {
    OutlinedTextField(
        colors = blackFormFieldColors(),
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = { Text(hint) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(7.dp))
}
