package dev.arsh.pull.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.arsh.pull.ui.components.Hairline
import dev.arsh.pull.ui.components.PullIcons
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.InkMute
import dev.arsh.pull.ui.theme.Mono
import dev.arsh.pull.ui.theme.Paper
import dev.arsh.pull.ui.theme.Signal
import java.util.Locale

enum class PullTab(val label: String, val icon: ImageVector) {
    PULL("Pull", PullIcons.ArrowDown),
    LIBRARY("Library", PullIcons.Layers),
    SETTINGS("Settings", PullIcons.Sliders)
}

@Composable
fun PullNavBar(selected: PullTab, onSelect: (PullTab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Paper)
            .navigationBarsPadding()
    ) {
        Hairline()
        BoxWithConstraints(Modifier.fillMaxWidth().height(58.dp)) {
            val itemWidth = maxWidth / PullTab.entries.size.toFloat()
            val position by animateFloatAsState(
                targetValue = selected.ordinal.toFloat(),
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "navPosition"
            )
            Row(Modifier.fillMaxSize()) {
                PullTab.entries.forEach { tab ->
                    NavItem(
                        tab = tab,
                        selected = tab == selected,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { onSelect(tab) }
                }
            }
            Box(
                modifier = Modifier
                    .offset(x = itemWidth * position)
                    .width(itemWidth)
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(Modifier.width(22.dp).height(2.dp).background(Signal))
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: PullTab,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Ink else InkMute,
        animationSpec = tween(180),
        label = "navTint"
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(color = Ink.copy(alpha = 0.06f)),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = tab.label.uppercase(Locale.US),
            color = tint,
            fontFamily = Mono,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
    }
}
