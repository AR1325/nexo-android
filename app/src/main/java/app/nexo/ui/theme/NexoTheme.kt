package app.nexo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NexoColors = darkColorScheme(
    primary = Color(0xFF9ABEFF),
    onPrimary = Color(0xFF10213F),
    secondary = Color(0xFFC0B6FF),
    onSecondary = Color(0xFF251B4B),
    background = Color(0xFF080B13),
    onBackground = Color(0xFFF3F5FC),
    surface = Color(0xFF141B2A),
    onSurface = Color(0xFFF3F5FC),
    surfaceVariant = Color(0xFF202A3D),
    onSurfaceVariant = Color(0xFFB8C1D5),
    outline = Color(0xFF53627C),
    error = Color(0xFFFF8B9A),
)

@Composable
fun NexoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NexoColors,
        content = content,
    )
}
