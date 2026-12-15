package dev.arsh.pull.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.arsh.pull.data.DownloadState
import dev.arsh.pull.data.EngineState
import dev.arsh.pull.data.HistoryItem
import dev.arsh.pull.data.MediaInfo
import dev.arsh.pull.ui.theme.Archivo
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.InkMute
import dev.arsh.pull.ui.theme.InkSoft
import dev.arsh.pull.ui.theme.Line
import dev.arsh.pull.ui.theme.Mono
import dev.arsh.pull.ui.theme.Moss
import dev.arsh.pull.ui.theme.MossWash
import dev.arsh.pull.ui.theme.OnPanel
import dev.arsh.pull.ui.theme.OnSignal
import dev.arsh.pull.ui.theme.Panel
import dev.arsh.pull.ui.theme.Paper
import dev.arsh.pull.ui.theme.PaperDeep
import dev.arsh.pull.ui.theme.PaperRaised
import dev.arsh.pull.ui.theme.Signal
import dev.arsh.pull.ui.theme.SignalDeep
import dev.arsh.pull.ui.theme.SignalWash
import dev.arsh.pull.util.Format
import java.io.File
import java.util.Locale

@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = InkMute,
    size: TextUnit = 10.sp,
    letterSpacing: TextUnit = 1.2.sp
) {
    Text(
        text = text.uppercase(Locale.US),
        modifier = modifier,
        color = color,
        fontFamily = Mono,
        fontWeight = FontWeight.Medium,
        fontSize = size,
        letterSpacing = letterSpacing,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun SectionHeader(
    index: String?,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) {
            Text(
                text = index,
                color = Signal,
                fontFamily = Mono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
            Text(
                text = " / ",
                color = InkMute,
                fontFamily = Mono,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
        }
        Text(
            text = title.uppercase(Locale.US),
            color = InkMute,
            fontFamily = Mono,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = Line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun EngineStatus(state: EngineState) {
    val pulse = rememberInfiniteTransition(label = "enginePulse")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "engineAlpha"
    )
    val (label, color) = when (state) {
        EngineState.Preparing -> "Warming up" to InkSoft
        EngineState.Ready -> "Engine ready" to Moss
        is EngineState.Error -> "Engine error" to SignalDeep
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .background(color.copy(alpha = if (state is EngineState.Preparing) alpha else 1f), CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        MonoLabel(label, color = InkMute, size = 9.sp, letterSpacing = 0.9.sp)
    }
}

@Composable
fun FormatTile(
    code: String,
    caption: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(if (selected) Ink else Color.Transparent, tween(200), label = "tileBg")
    val fg by animateColorAsState(if (selected) Paper else Ink, tween(200), label = "tileFg")
    val edge by animateColorAsState(if (selected) Ink else Line, tween(200), label = "tileEdge")
    Column(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(1.dp, edge, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = code,
                color = fg,
                fontFamily = Archivo,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(6.dp)
                    .background(if (selected) Signal else Line, CircleShape)
            )
        }
        MonoLabel(
            text = caption,
            color = if (selected) Paper.copy(alpha = 0.55f) else InkMute,
            size = 9.sp,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun QualityChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) SignalWash else Color.Transparent, tween(160), label = "chipBg")
    val edge by animateColorAsState(if (selected) Signal else Line, tween(160), label = "chipEdge")
    val fg by animateColorAsState(if (selected) SignalDeep else InkSoft, tween(160), label = "chipFg")
    Box(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .border(1.dp, edge, RoundedCornerShape(3.dp))
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            color = fg,
            fontFamily = Mono,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
fun PullCta(enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "ctaScale"
    )
    val bg by animateColorAsState(
        if (enabled) Ink else Ink.copy(alpha = 0.2f),
        tween(200),
        label = "ctaBg"
    )
    val onSignal = if (enabled) OnSignal else OnSignal.copy(alpha = 0.5f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Paper),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(start = 18.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "PULL",
            color = if (enabled) Paper else Ink.copy(alpha = 0.5f),
            fontFamily = Archivo,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            letterSpacing = 3.5.sp,
            modifier = Modifier.weight(1f)
        )
        MonoLabel(
            text = if (enabled) "Ready" else "No link",
            color = if (enabled) Paper.copy(alpha = 0.45f) else Ink.copy(alpha = 0.5f),
            size = 9.sp
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (enabled) Signal else Signal.copy(alpha = 0.28f),
                    RoundedCornerShape(3.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PullIcons.ArrowDown,
                contentDescription = null,
                tint = onSignal,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun TextAction(
    label: String,
    color: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label.uppercase(Locale.US),
            color = color,
            fontFamily = Mono,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
fun MediaThumb(item: HistoryItem, size: Dp) {
    val model: Any? = item.thumbPath?.let { File(it) }
        ?: item.thumbUrl
        ?: item.uri.takeIf { item.isImage }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(PaperDeep),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (item.isAudio) PullIcons.Levels else PullIcons.Play,
                contentDescription = null,
                tint = InkMute,
                modifier = Modifier.size(size * 0.32f)
            )
        }
    }
}

@Composable
fun PreviewStrip(info: MediaInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(PaperRaised)
            .border(1.dp, Line, RoundedCornerShape(4.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(PaperDeep),
            contentAlignment = Alignment.Center
        ) {
            if (!info.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = info.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(PullIcons.Play, contentDescription = null, tint = InkMute, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = info.title,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                info.source.uppercase(Locale.US),
                Format.duration(info.durationSeconds),
                info.uploader?.takeIf { it.isNotBlank() }?.let { "@$it" }
            ).joinToString("  ·  ")
            MonoLabel(meta, size = 9.sp, letterSpacing = 0.6.sp)
        }
    }
}

@Composable
fun ProgressPanel(state: DownloadState.Running, onCancel: () -> Unit) {
    val target = (state.percent / 100f).coerceIn(0f, 1f)
    val animated by animateFloatAsState(target, tween(420, easing = FastOutSlowInEasing), label = "progress")
    val stage = Format.stage(state.line)
    val eta = Format.eta(state.etaSeconds)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Panel)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(Signal, CircleShape))
            Spacer(Modifier.width(7.dp))
            MonoLabel(
                text = "Pulling ${state.format.label}",
                color = Signal,
                size = 9.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${state.percent.toInt()}%",
                color = OnPanel,
                fontFamily = Mono,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = state.title?.takeIf { it.isNotBlank() } ?: "Preparing your file…",
            color = OnPanel,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(OnPanel.copy(alpha = 0.16f))
        ) {
            if (target > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(animated)
                        .fillMaxHeight()
                        .background(Signal)
                )
            } else {
                IndeterminateBar()
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel(stage, color = OnPanel.copy(alpha = 0.5f), size = 9.sp)
            Spacer(Modifier.weight(1f))
            if (eta.isNotBlank()) {
                MonoLabel(eta, color = OnPanel.copy(alpha = 0.5f), size = 9.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextAction(
                label = "Cancel",
                color = OnPanel.copy(alpha = 0.72f),
                onClick = onCancel,
                icon = PullIcons.Close
            )
        }
    }
}

@Composable
private fun IndeterminateBar() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val shift = rememberInfiniteTransition(label = "bar")
        val position by shift.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing)),
            label = "barPosition"
        )
        Box(
            Modifier
                .fillMaxWidth(0.3f)
                .fillMaxHeight()
                .offset(x = maxWidth * (position * 1.3f - 0.3f))
                .background(Signal)
        )
    }
}

@Composable
fun SuccessPanel(
    item: HistoryItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown = true }
    val badge by animateFloatAsState(
        targetValue = if (shown) 1f else 0.5f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "badge"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(MossWash)
            .border(1.dp, Moss.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = badge
                        scaleY = badge
                    }
                    .background(Ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(PullIcons.Check, contentDescription = null, tint = MossWash, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("Saved to Downloads/Pull", color = Moss, size = 9.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.fileName,
                    color = Ink,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                MonoLabel(
                    "${item.format} · ${item.quality} · ${Format.bytes(item.sizeBytes)}",
                    size = 9.sp,
                    letterSpacing = 0.6.sp
                )
            }
        }
        Hairline(color = Moss.copy(alpha = 0.2f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextAction("Open", Ink, onOpen, PullIcons.Play)
            TextAction("Share", Ink, onShare, PullIcons.Export)
            TextAction("Done", Moss, onDismiss)
        }
    }
}

@Composable
fun FailurePanel(message: String, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SignalWash)
            .border(1.dp, Signal.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(SignalDeep, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(PullIcons.Close, contentDescription = null, tint = SignalWash, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("Pull failed", color = SignalDeep, size = 9.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = message,
                    color = Ink,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Hairline(color = Signal.copy(alpha = 0.22f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextAction("Dismiss", InkSoft, onDismiss)
            TextAction("Try again", SignalDeep, onRetry)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    destructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PaperRaised,
        shape = RoundedCornerShape(4.dp),
        tonalElevation = 0.dp,
        title = {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Ink)
        },
        text = {
            Text(body, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        },
        confirmButton = {
            TextAction(confirmLabel, if (destructive) SignalDeep else Ink, onConfirm)
        },
        dismissButton = {
            TextAction("Cancel", InkMute, onDismiss)
        }
    )
}
