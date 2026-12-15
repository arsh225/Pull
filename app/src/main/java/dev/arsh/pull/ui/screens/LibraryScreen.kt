package dev.arsh.pull.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arsh.pull.PullViewModel
import dev.arsh.pull.data.HistoryItem
import dev.arsh.pull.ui.components.ConfirmDialog
import dev.arsh.pull.ui.components.Hairline
import dev.arsh.pull.ui.components.MediaThumb
import dev.arsh.pull.ui.components.MonoLabel
import dev.arsh.pull.ui.components.PullIcons
import dev.arsh.pull.ui.components.TextAction
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.InkMute
import dev.arsh.pull.ui.theme.InkSoft
import dev.arsh.pull.ui.theme.Line
import dev.arsh.pull.ui.theme.Mono
import dev.arsh.pull.ui.theme.Paper
import dev.arsh.pull.ui.theme.PaperRaised
import dev.arsh.pull.ui.theme.Signal
import dev.arsh.pull.ui.theme.SignalDeep
import dev.arsh.pull.util.Format
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LibraryScreen(vm: PullViewModel, onGoPull: () -> Unit) {
    val history by vm.history.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<HistoryItem?>(null) }

    val filtered = remember(history, filter) {
        when (filter) {
            1 -> history.filter { !it.isAudio && !it.isImage }
            2 -> history.filter { it.isAudio }
            3 -> history.filter { it.isImage }
            else -> history
        }
    }
    val groups = remember(filtered) { groupByDay(filtered) }
    val totalBytes = remember(history) { history.sumOf { it.sizeBytes } }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink
                )
                Spacer(Modifier.height(5.dp))
                MonoLabel(
                    text = if (history.isEmpty()) "Nothing saved yet"
                    else "${history.size} files · ${Format.bytes(totalBytes)}",
                    size = 9.sp,
                    letterSpacing = 0.9.sp
                )
            }
        }

        FilterTabs(
            selected = filter,
            counts = listOf(
                history.size,
                history.count { !it.isAudio && !it.isImage },
                history.count { it.isAudio },
                history.count { it.isImage }
            ),
            onSelect = { filter = it }
        )
        Hairline()

        if (filtered.isEmpty()) {
            EmptyLibrary(
                hasAny = history.isNotEmpty(),
                onGoPull = onGoPull,
                onReset = { filter = 0 }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
            ) {
                groups.forEach { (label, groupItems) ->
                    item(key = "day-${label}-${groupItems.first().id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoLabel(label, size = 9.sp, letterSpacing = 1.1.sp)
                            Spacer(Modifier.width(10.dp))
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(Line)
                            )
                        }
                    }
                    itemsIndexed(groupItems, key = { _, item -> item.id }) { index, item ->
                        LibraryRow(
                            item = item,
                            onOpen = { vm.open(item) },
                            onShare = { vm.share(item) },
                            onDelete = { pendingDelete = item }
                        )
                        if (index != groupItems.lastIndex) {
                            Hairline(Modifier.padding(horizontal = 20.dp))
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        ConfirmDialog(
            title = "Delete this file?",
            body = "This removes the entry from Pull and deletes the saved file from Downloads/Pull. It can't be undone.",
            confirmLabel = "Delete file",
            destructive = true,
            onConfirm = {
                vm.deleteItem(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun FilterTabs(selected: Int, counts: List<Int>, onSelect: (Int) -> Unit) {
    val labels = listOf("All", "Video", "Audio", "Photos")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = selected == index
            val color by animateColorAsState(
                targetValue = if (active) Ink else InkMute,
                animationSpec = tween(160),
                label = "filterColor"
            )
            Column(
                modifier = Modifier
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label.uppercase(Locale.US),
                        color = color,
                        fontFamily = Mono,
                        fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = counts[index].toString(),
                        color = if (active) SignalDeep else InkMute.copy(alpha = 0.7f),
                        fontFamily = Mono,
                        fontSize = 9.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .width(20.dp)
                        .height(2.dp)
                        .background(if (active) Signal else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun LibraryRow(
    item: HistoryItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaThumb(item, 62.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                MonoLabel(
                    text = "${item.source} · ${item.format} · ${item.quality} · ${Format.bytes(item.sizeBytes)}",
                    size = 9.sp,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { menu = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "···",
                    color = InkMute,
                    fontFamily = dev.arsh.pull.ui.theme.Archivo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 1.sp
                )
            }
        }
        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            modifier = Modifier.background(PaperRaised),
            offset = DpOffset(x = (-8).dp, y = 0.dp)
        ) {
            MenuRow("Open", PullIcons.Play, Ink) {
                menu = false
                onOpen()
            }
            MenuRow("Share", PullIcons.Export, Ink) {
                menu = false
                onShare()
            }
            HorizontalDivider(color = Line, thickness = 1.dp)
            MenuRow("Delete", PullIcons.Trash, SignalDeep) {
                menu = false
                onDelete()
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label.uppercase(Locale.US),
                color = color,
                fontFamily = Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )
        },
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
    )
}

@Composable
private fun EmptyLibrary(hasAny: Boolean, onGoPull: () -> Unit, onReset: () -> Unit) {
    val line = Line
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp)
                .drawBehind {
                    val stroke = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(7.dp.toPx(), 7.dp.toPx())
                        )
                    )
                    drawRoundRect(
                        color = line,
                        style = stroke,
                        cornerRadius = CornerRadius(5.dp.toPx())
                    )
                }
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (hasAny) PullIcons.Layers else PullIcons.ArrowDown,
                contentDescription = null,
                tint = InkMute,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (hasAny) "Nothing in this filter" else "Nothing pulled yet",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink
            )
            Spacer(Modifier.height(7.dp))
            MonoLabel(
                text = if (hasAny) "Try another filter" else "Paste a link on the Pull tab",
                size = 9.sp,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(14.dp))
            if (hasAny) {
                TextAction("Show all", Ink, onReset)
            } else {
                TextAction("Go pull", SignalDeep, onGoPull, PullIcons.ArrowDown)
            }
        }
    }
}

private fun groupByDay(items: List<HistoryItem>): List<Pair<String, List<HistoryItem>>> {
    if (items.isEmpty()) return emptyList()
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    return items.groupBy { item ->
        val date = Instant.ofEpochMilli(item.createdAt).atZone(zone).toLocalDate()
        when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year ->
                date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)).uppercase(Locale.US)
            else ->
                date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)).uppercase(Locale.US)
        }
    }.toList()
}
