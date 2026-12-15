package dev.arsh.pull.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arsh.pull.PullViewModel
import dev.arsh.pull.data.DownloadState
import dev.arsh.pull.data.EngineState
import dev.arsh.pull.data.HistoryItem
import dev.arsh.pull.data.MediaInfo
import dev.arsh.pull.data.OutputFormat
import dev.arsh.pull.data.PullRequest
import dev.arsh.pull.ui.components.EngineStatus
import dev.arsh.pull.ui.components.FailurePanel
import dev.arsh.pull.ui.components.FormatTile
import dev.arsh.pull.ui.components.Hairline
import dev.arsh.pull.ui.components.MediaThumb
import dev.arsh.pull.ui.components.MonoLabel
import dev.arsh.pull.ui.components.PreviewStrip
import dev.arsh.pull.ui.components.ProgressPanel
import dev.arsh.pull.ui.components.PullCta
import dev.arsh.pull.ui.components.PullIcons
import dev.arsh.pull.ui.components.QualityChip
import dev.arsh.pull.ui.components.SectionHeader
import dev.arsh.pull.ui.components.SuccessPanel
import dev.arsh.pull.ui.components.TextAction
import dev.arsh.pull.ui.theme.Archivo
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.InkMute
import dev.arsh.pull.ui.theme.InkSoft
import dev.arsh.pull.ui.theme.Line
import dev.arsh.pull.ui.theme.Moss
import dev.arsh.pull.ui.theme.MossWash
import dev.arsh.pull.ui.theme.Paper
import dev.arsh.pull.ui.theme.PaperDeep
import dev.arsh.pull.ui.theme.PaperRaised
import dev.arsh.pull.ui.theme.Signal
import dev.arsh.pull.ui.theme.SignalDeep
import dev.arsh.pull.ui.theme.SignalWash
import dev.arsh.pull.util.Format
import dev.arsh.pull.util.Urls

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PullScreen(vm: PullViewModel, onOpenLibrary: () -> Unit) {
    val url by vm.url.collectAsStateWithLifecycle()
    val format by vm.format.collectAsStateWithLifecycle()
    val photoSource by vm.photoSource.collectAsStateWithLifecycle()
    val quality by vm.quality.collectAsStateWithLifecycle()
    val probe by vm.probe.collectAsStateWithLifecycle()
    val probing by vm.probing.collectAsStateWithLifecycle()
    val probeFailed by vm.probeFailed.collectAsStateWithLifecycle()
    val download by vm.download.collectAsStateWithLifecycle()
    val engine by vm.engine.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val supported = remember(url) { Urls.normalize(url) != null }
    val busy = download is DownloadState.Running

    var pending by remember { mutableStateOf<PullRequest?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        pending?.let(vm::start)
        pending = null
    }

    val onPull: () -> Unit = {
        vm.buildRequest()?.let { request ->
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                pending = request
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                vm.start(request)
            }
        }
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(360),
        label = "pullEnterAlpha"
    )
    val enterRise by animateDpAsState(
        targetValue = if (entered) 0.dp else 10.dp,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "pullEnterRise"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterRise.toPx()
            }
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Pull",
                        style = MaterialTheme.typography.displayLarge,
                        color = Ink
                    )
                    Box(
                        Modifier
                            .padding(start = 5.dp, bottom = 7.dp)
                            .size(10.dp)
                            .background(Signal)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(Signal, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    MonoLabel("Reels in, files out", size = 9.sp, letterSpacing = 1.5.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                MonoLabel("Engine", size = 9.sp, color = InkMute)
                Spacer(Modifier.height(6.dp))
                EngineStatus(engine)
            }
        }

        Spacer(Modifier.height(28.dp))

        if (engine is EngineState.Error) {
            EngineErrorBar(
                message = (engine as EngineState.Error).message,
                onRetry = vm::retryEngine
            )
            Spacer(Modifier.height(20.dp))
        }

        SectionHeader("01", "Source")
        Spacer(Modifier.height(10.dp))
        IntakeCard(
            url = url,
            supported = supported,
            probing = probing,
            probeFailed = probeFailed,
            probe = probe,
            enabled = !busy,
            onUrlChange = vm::onUrlChange,
            onPaste = {
                val text = clipboard.getText()?.text
                if (!text.isNullOrBlank()) {
                    vm.onUrlChange(Urls.extract(text) ?: text.trim())
                }
            },
            onClear = vm::clearUrl
        )

        AnimatedVisibility(
            visible = probe != null,
            enter = fadeIn(tween(200)) + expandVertically(tween(260)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
        ) {
            probe?.let { info ->
                Column {
                    Spacer(Modifier.height(8.dp))
                    PreviewStrip(info)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        SectionHeader("02", "Format")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormatTile(
                code = "MP4",
                caption = "Video file",
                selected = format == OutputFormat.VIDEO,
                enabled = !busy,
                onClick = { vm.selectFormat(OutputFormat.VIDEO) },
                modifier = Modifier.weight(1f)
            )
            FormatTile(
                code = "MP3",
                caption = "Audio file",
                selected = format == OutputFormat.AUDIO,
                enabled = !busy,
                onClick = { vm.selectFormat(OutputFormat.AUDIO) },
                modifier = Modifier.weight(1f)
            )
            if (photoSource) {
                FormatTile(
                    code = "JPG",
                    caption = "Photo file",
                    selected = format == OutputFormat.PHOTO,
                    enabled = !busy,
                    onClick = { vm.selectFormat(OutputFormat.PHOTO) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        SectionHeader(
            index = "03",
            title = "Quality",
            trailing = if (format == OutputFormat.AUDIO) {
                { MonoLabel("kbps", size = 9.sp) }
            } else null
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            vm.qualityOptions().forEach { option ->
                QualityChip(
                    label = option,
                    selected = option == quality,
                    enabled = !busy,
                    onClick = { vm.selectQuality(option) }
                )
            }
        }

        Spacer(Modifier.height(26.dp))

        AnimatedContent(
            targetState = download,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(280)) { it / 10 }) togetherWith
                    fadeOut(tween(120)) using SizeTransform(clip = false)
            },
            contentKey = { it::class },
            label = "downloadState",
            modifier = Modifier.fillMaxWidth()
        ) { state ->
            when (state) {
                DownloadState.Idle -> PullCta(
                    enabled = supported,
                    onClick = onPull
                )

                is DownloadState.Running -> ProgressPanel(
                    state = state,
                    onCancel = vm::cancel
                )

                is DownloadState.Succeeded -> SuccessPanel(
                    item = state.item,
                    onOpen = { vm.open(state.item) },
                    onShare = { vm.share(state.item) },
                    onDismiss = vm::dismiss
                )

                is DownloadState.Failed -> FailurePanel(
                    message = state.message,
                    onRetry = vm::retry,
                    onDismiss = vm::dismiss
                )
            }
        }

        val recent = history.take(2)
        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(30.dp))
            SectionHeader(
                index = null,
                title = "Recent",
                trailing = { TextAction("All files", Ink, onOpenLibrary) }
            )
            Spacer(Modifier.height(4.dp))
            recent.forEachIndexed { index, item ->
                RecentRow(item) { vm.open(item) }
                if (index != recent.lastIndex) Hairline()
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun EngineErrorBar(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SignalWash)
            .border(1.dp, Signal.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            MonoLabel("Engine offline", color = SignalDeep, size = 9.sp)
            Spacer(Modifier.height(3.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextAction("Retry", SignalDeep, onRetry)
    }
}

@Composable
private fun IntakeCard(
    url: String,
    supported: Boolean,
    probing: Boolean,
    probeFailed: Boolean,
    probe: MediaInfo?,
    enabled: Boolean,
    onUrlChange: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit
) {
    val status: String
    val statusColor: androidx.compose.ui.graphics.Color
    val statusBgTarget: androidx.compose.ui.graphics.Color
    when {
        url.isBlank() -> {
            status = "Accepts YouTube, Instagram + Spotify"
            statusColor = InkMute
            statusBgTarget = PaperDeep
        }

        !supported -> {
            status = "That link won't work"
            statusColor = SignalDeep
            statusBgTarget = SignalWash
        }

        probing -> {
            status = "Reading link…"
            statusColor = InkSoft
            statusBgTarget = PaperDeep
        }

        probe != null -> {
            status = "Ready · ${probe.source} · ${Format.duration(probe.durationSeconds)}"
            statusColor = Moss
            statusBgTarget = MossWash
        }

        probeFailed -> {
            status = "Link accepted · preview unavailable"
            statusColor = SignalDeep
            statusBgTarget = PaperDeep
        }

        else -> {
            status = "Link accepted"
            statusColor = InkSoft
            statusBgTarget = PaperDeep
        }
    }
    val statusBg by androidx.compose.animation.animateColorAsState(
        targetValue = statusBgTarget,
        animationSpec = tween(220),
        label = "statusBg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(PaperRaised)
            .border(1.dp, Line, RoundedCornerShape(4.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = url,
                onValueChange = onUrlChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Archivo,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Ink
                ),
                cursorBrush = SolidColor(Signal),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (url.isEmpty()) {
                            Text(
                                text = "Paste a link",
                                color = InkMute,
                                fontFamily = Archivo,
                                fontSize = 15.sp
                            )
                        }
                        inner()
                    }
                }
            )
            if (url.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = enabled, onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PullIcons.Close,
                        contentDescription = "Clear link",
                        tint = InkMute,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Paper)
                    .border(1.dp, Line, RoundedCornerShape(3.dp))
                    .clickable(enabled = enabled, onClick = onPaste),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PullIcons.Clipboard,
                    contentDescription = "Paste link",
                    tint = Ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(statusBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(5.dp).background(statusColor, CircleShape))
            Spacer(Modifier.width(7.dp))
            MonoLabel(
                text = status,
                color = statusColor,
                size = 9.sp,
                letterSpacing = 0.5.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecentRow(item: HistoryItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaThumb(item, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            MonoLabel(
                text = "${item.format} · ${item.quality} · ${Format.bytes(item.sizeBytes)}",
                size = 9.sp,
                letterSpacing = 0.5.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = PullIcons.Export,
            contentDescription = null,
            tint = InkMute,
            modifier = Modifier.size(15.dp)
        )
    }
}
