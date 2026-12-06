package dev.arsh.pull.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arsh.pull.PullViewModel
import dev.arsh.pull.data.EngineState
import dev.arsh.pull.ui.components.ConfirmDialog
import dev.arsh.pull.ui.components.Hairline
import dev.arsh.pull.ui.components.MonoLabel
import dev.arsh.pull.ui.components.SectionHeader
import dev.arsh.pull.ui.components.TextAction
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.InkMute
import dev.arsh.pull.ui.theme.InkSoft
import dev.arsh.pull.ui.theme.Moss
import dev.arsh.pull.ui.theme.SignalDeep
import dev.arsh.pull.ui.theme.SignalWash

@Composable
fun SettingsScreen(vm: PullViewModel) {
    val engine by vm.engine.collectAsStateWithLifecycle()
    val version by vm.version.collectAsStateWithLifecycle()
    val cookies by vm.cookies.collectAsStateWithLifecycle()
    val updating by vm.updating.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    val cookiePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(vm::importCookies)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = Ink
        )
        Spacer(Modifier.height(6.dp))
        MonoLabel("Pull 1.1.0 · on-device", size = 9.sp, letterSpacing = 1.4.sp)

        Spacer(Modifier.height(30.dp))
        SectionHeader("01", "Engine")
        Spacer(Modifier.height(4.dp))
        SettingRow(
            title = "Status",
            subtitle = "yt-dlp + FFmpeg, running locally",
            value = when (engine) {
                EngineState.Preparing -> "Warming up"
                EngineState.Ready -> "Ready"
                is EngineState.Error -> "Offline"
            },
            valueColor = when (engine) {
                EngineState.Ready -> Moss
                is EngineState.Error -> SignalDeep
                else -> InkSoft
            }
        )
        Hairline()
        SettingRow(
            title = "Extractor version",
            subtitle = if (version == null) "Bundled with the app" else "Updated on this phone",
            value = version ?: "Bundled"
        )
        Hairline()
        SettingRow(
            title = "Update extractor",
            subtitle = "Pull the latest stable yt-dlp",
            action = if (updating) "Updating…" else "Update",
            enabled = !updating,
            onClick = vm::updateEngine
        )
        if (engine is EngineState.Error) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(SignalWash)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = (engine as EngineState.Error).message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                TextAction("Retry", SignalDeep, vm::retryEngine)
            }
        }

        Spacer(Modifier.height(26.dp))
        SectionHeader("02", "Instagram")
        Spacer(Modifier.height(4.dp))
        SettingRow(
            title = "Cookies file",
            subtitle = if (cookies) "Signed-in requests enabled" else "Not added",
            action = if (cookies) "Remove" else "Import",
            actionColor = if (cookies) SignalDeep else Ink,
            onClick = {
                if (cookies) vm.removeCookies()
                else cookiePicker.launch(arrayOf("*/*"))
            }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Instagram sometimes serves reels only to signed-in sessions. " +
                "Export a cookies.txt from a browser where you're logged in, then import it here. " +
                "It stays on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft
        )

        Spacer(Modifier.height(26.dp))
        SectionHeader("03", "Files")
        Spacer(Modifier.height(4.dp))
        SettingRow(
            title = "Save location",
            subtitle = "Downloads/Pull",
            value = "Fixed"
        )
        Hairline()
        SettingRow(
            title = "Clear history",
            subtitle = "Removes entries only — files stay on your phone",
            action = "Clear",
            actionColor = SignalDeep,
            onClick = { confirmClear = true }
        )

        Spacer(Modifier.height(26.dp))
        SectionHeader("04", "About")
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Pull reads links and converts media entirely on your phone. " +
                "Nothing is uploaded to a server.",
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("Pull 1.1.0", size = 9.sp)
            Spacer(Modifier.weight(1f))
            MonoLabel("Arm64 · Android 10+", size = 9.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Only save media you have the right to keep.",
            style = MaterialTheme.typography.bodySmall,
            color = SignalDeep
        )

        Spacer(Modifier.height(34.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MonoLabel("Reels in, files out", size = 8.sp, letterSpacing = 2.sp, color = InkMute)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear history?",
            body = "This clears the Pull library list. Files already saved in Downloads/Pull stay on your phone.",
            confirmLabel = "Clear history",
            destructive = true,
            onConfirm = {
                vm.clearHistory()
                confirmClear = false
            },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color = Ink,
    action: String? = null,
    actionColor: Color = Ink,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val rowClick = if (action == null) onClick else null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (rowClick != null) Modifier.clickable(enabled = enabled, onClick = rowClick)
                else Modifier
            )
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = Ink
            )
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSoft
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            MonoLabel(value, color = valueColor, size = 9.sp, letterSpacing = 0.6.sp)
        }
        if (action != null) {
            Spacer(Modifier.width(6.dp))
            TextAction(
                label = action,
                color = if (enabled) actionColor else InkMute,
                onClick = { if (enabled) onClick?.invoke() }
            )
        }
    }
}
