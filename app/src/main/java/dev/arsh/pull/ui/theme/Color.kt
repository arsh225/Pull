package dev.arsh.pull.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Brand tokens for one light/dark mode. */
internal data class PullPalette(
    val paper: Color,
    val paperRaised: Color,
    val paperDeep: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkMute: Color,
    val line: Color,
    val signal: Color,
    val signalDeep: Color,
    val signalWash: Color,
    val moss: Color,
    val mossWash: Color,
    val panel: Color,
    val onPanel: Color,
    val onSignal: Color
)

internal val LightPalette = PullPalette(
    paper = Color(0xFFF4F1E8),
    paperRaised = Color(0xFFFAF8F1),
    paperDeep = Color(0xFFE9E4D6),
    ink = Color(0xFF14130F),
    inkSoft = Color(0xFF555147),
    inkMute = Color(0xFF8A8477),
    line = Color(0xFFD9D3C2),
    signal = Color(0xFFE8471C),
    signalDeep = Color(0xFFB8340F),
    signalWash = Color(0xFFFBE4DC),
    moss = Color(0xFF2C6649),
    mossWash = Color(0xFFE3EBE2),
    panel = Color(0xFF14130F),
    onPanel = Color(0xFFF4F1E8),
    onSignal = Color(0xFF14130F)
)

internal val DarkPalette = PullPalette(
    paper = Color(0xFF131210),
    paperRaised = Color(0xFF1C1A16),
    paperDeep = Color(0xFF26231D),
    ink = Color(0xFFF3EFE4),
    inkSoft = Color(0xFFBDB6A6),
    inkMute = Color(0xFF938C7C),
    line = Color(0xFF35312A),
    signal = Color(0xFFFF5A2B),
    signalDeep = Color(0xFFFF8D6B),
    signalWash = Color(0xFF38201A),
    moss = Color(0xFF86CFA6),
    mossWash = Color(0xFF1B2A22),
    panel = Color(0xFF1E1B16),
    onPanel = Color(0xFFF3EFE4),
    onSignal = Color(0xFF171008)
)

internal val LocalPullPalette = staticCompositionLocalOf { LightPalette }

// Theme-aware tokens. Call sites keep using the same names they always did.
val Paper: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.paper
val PaperRaised: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.paperRaised
val PaperDeep: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.paperDeep
val Ink: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.ink
val InkSoft: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.inkSoft
val InkMute: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.inkMute
val Line: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.line
val Signal: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.signal
val SignalDeep: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.signalDeep
val SignalWash: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.signalWash
val Moss: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.moss
val MossWash: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.mossWash
val Panel: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.panel
val OnPanel: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.onPanel
val OnSignal: Color
    @Composable @ReadOnlyComposable get() = LocalPullPalette.current.onSignal
