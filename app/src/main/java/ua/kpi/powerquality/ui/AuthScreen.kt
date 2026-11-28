package ua.kpi.powerquality.ui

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val emailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/** Екран входу через тестовий REST endpoint DummyJSON. */
@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var username by rememberSaveable { mutableStateOf("emilys") }
    var password by rememberSaveable { mutableStateOf("emilyspass") }
    var localError by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Вхід до системи", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Power Quality Monitor • Варіант 20", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text("Серверна авторизація через REST API та JWT", color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = username,
            onValueChange = { username = it; localError = "" },
            label = { Text("Ім'я користувача") },
            supportingText = { Text("Тестовий обліковий запис: emilys") },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = password,
            onValueChange = { password = it; localError = "" },
            label = { Text("Пароль") },
            supportingText = { Text("Тестовий пароль: emilyspass") },
            isError = localError.startsWith("Пароль"),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                localError = when {
                    username.isBlank() -> "Введіть ім'я користувача."
                    password.isBlank() -> "Пароль не може бути порожнім."
                    else -> ""
                }
                if (localError.isBlank()) onLogin(username.trim(), password)
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            } else {
                Text("Увійти через API")
            }
        }
        TextButton(
            onClick = onNavigateToRegister,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Переглянути форму реєстрації")
        }
        val visibleError = localError.ifBlank { errorMessage.orEmpty() }
        if (visibleError.isNotBlank()) {
            Text(
                visibleError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Використовується навчальний тестовий API DummyJSON. Після входу сервер повертає JWT, який зберігається у Preferences DataStore та передається в Authorization: Bearer.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Демонстраційна форма перевірки реєстраційних полів; створення сервераного користувача API не виконує. */
@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Перевірка реєстраційної форми", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Power Quality Monitor • Варіант 20", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = name, onValueChange = { name = it; message = "" },
            label = { Text("Ім’я") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = email, onValueChange = { email = it; message = "" },
            label = { Text("Електронна пошта") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = password, onValueChange = { password = it; message = "" },
            label = { Text("Пароль") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            colors = blackFormFieldColors(),
            value = confirmation, onValueChange = { confirmation = it; message = "" },
            label = { Text("Підтвердження пароля") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                message = when {
                    name.isBlank() -> "Введіть ім’я."
                    !emailPattern.matches(email.trim()) -> "Введіть коректну електронну пошту."
                    password.length < 8 || password.none(Char::isLetter) || password.none(Char::isDigit) ->
                        "Пароль має містити не менше 8 символів, літеру та цифру."
                    confirmation != password -> "Паролі не збігаються."
                    else -> "Форму перевірено. DummyJSON не створює користувачів через цей навчальний застосунок. Для входу використайте emilys / emilyspass."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Перевірити форму") }
        TextButton(onClick = onNavigateToLogin, modifier = Modifier.fillMaxWidth()) {
            Text("Повернутися до входу")
        }
        if (message.isNotBlank()) {
            Text(
                message,
                color = if (message.startsWith("Форму")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}
