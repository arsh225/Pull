package dev.arsh.pull.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun pullScheme(p: PullPalette, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.ink,
        onPrimary = p.paper,
        primaryContainer = p.ink,
        onPrimaryContainer = p.paper,
        secondary = p.signal,
        onSecondary = p.ink,
        secondaryContainer = p.signalWash,
        onSecondaryContainer = p.signalDeep,
        tertiary = p.moss,
        onTertiary = p.paper,
        background = p.paper,
        onBackground = p.ink,
        surface = p.paper,
        onSurface = p.ink,
        surfaceVariant = p.paperDeep,
        onSurfaceVariant = p.inkSoft,
        surfaceContainerLowest = p.paperRaised,
        surfaceContainerLow = p.paperRaised,
        surfaceContainer = p.paperRaised,
        surfaceContainerHigh = p.paperDeep,
        surfaceContainerHighest = p.paperDeep,
        surfaceDim = p.paperDeep,
        surfaceBright = p.paperRaised,
        surfaceTint = Color.Transparent,
        inverseSurface = p.ink,
        inverseOnSurface = p.paper,
        outline = p.line,
        outlineVariant = p.paperDeep,
        error = p.signalDeep,
        onError = p.paper,
        errorContainer = p.signalWash,
        onErrorContainer = p.signalDeep
    )
}

private val PullShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun PullTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPullPalette provides palette) {
        MaterialTheme(
            colorScheme = pullScheme(palette, dark),
            typography = PullTypography,
            shapes = PullShapes,
            content = content
        )
    }
}
