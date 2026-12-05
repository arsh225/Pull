package dev.arsh.pull.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PullColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    primaryContainer = Ink,
    onPrimaryContainer = Paper,
    secondary = Signal,
    onSecondary = Ink,
    secondaryContainer = SignalWash,
    onSecondaryContainer = SignalDeep,
    tertiary = Moss,
    onTertiary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperDeep,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = PaperRaised,
    surfaceContainerLow = PaperRaised,
    surfaceContainer = PaperRaised,
    surfaceContainerHigh = PaperDeep,
    surfaceContainerHighest = PaperDeep,
    surfaceDim = PaperDeep,
    surfaceBright = PaperRaised,
    surfaceTint = Color.Transparent,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    outline = Line,
    outlineVariant = PaperDeep,
    error = SignalDeep,
    onError = Paper,
    errorContainer = SignalWash,
    onErrorContainer = SignalDeep
)

private val PullShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun PullTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PullColors,
        typography = PullTypography,
        shapes = PullShapes,
        content = content
    )
}
