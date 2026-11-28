package ua.kpi.powerquality.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PowerQualityColors = darkColorScheme(
    primary = Color(0xFF4ADBC5),
    onPrimary = Color(0xFF00201B),
    secondary = Color(0xFF9BD7D0),
    background = Color(0xFF08151D),
    onBackground = Color(0xFFE9F4F5),
    surface = Color(0xFF122630),
    onSurface = Color(0xFFE9F4F5),
    surfaceVariant = Color(0xFF1B3540),
    onSurfaceVariant = Color(0xFFB5C8CC),
    error = Color(0xFFFF7373)
)

@Composable
fun PowerQualityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PowerQualityColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
