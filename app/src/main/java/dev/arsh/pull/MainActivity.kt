package dev.arsh.pull

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.arsh.pull.ui.PullNavBar
import dev.arsh.pull.ui.PullTab
import dev.arsh.pull.ui.screens.LibraryScreen
import dev.arsh.pull.ui.screens.PullScreen
import dev.arsh.pull.ui.screens.SettingsScreen
import dev.arsh.pull.ui.theme.Ink
import dev.arsh.pull.ui.theme.Mono
import dev.arsh.pull.ui.theme.Paper
import dev.arsh.pull.ui.theme.PullTheme
import dev.arsh.pull.util.Urls
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val incoming = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        Urls.extract(intent?.sharedText().orEmpty())
            ?.let { incoming.value = it }

        setContent {
            PullTheme {
                val vm: PullViewModel = viewModel()
                val shared by incoming.collectAsStateWithLifecycle()
                PullRoot(
                    vm = vm,
                    incoming = shared,
                    onIncomingConsumed = { incoming.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Urls.extract(intent.sharedText())
            ?.let { incoming.value = it }
    }

    /** Some share sheets put the link in the clip data instead of EXTRA_TEXT. */
    private fun Intent.sharedText(): String {
        val direct = getStringExtra(Intent.EXTRA_TEXT)
        if (!direct.isNullOrBlank()) return direct
        val item = clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return ""
        return item.text?.toString() ?: item.uri?.toString().orEmpty()
    }
}

@Composable
private fun PullRoot(
    vm: PullViewModel,
    incoming: String?,
    onIncomingConsumed: () -> Unit
) {
    var tabOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val tab = PullTab.entries[tabOrdinal]
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    LaunchedEffect(incoming) {
        if (!incoming.isNullOrBlank()) {
            vm.prefill(incoming)
            tabOrdinal = PullTab.PULL.ordinal
            onIncomingConsumed()
        }
    }

    Scaffold(
        containerColor = Paper,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    containerColor = Ink,
                    contentColor = Paper,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = data.visuals.message,
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        },
        bottomBar = {
            PullNavBar(tab) { tabOrdinal = it.ordinal }
        }
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (fadeIn(tween(220)) + slideInHorizontally(tween(300)) {
                    if (forward) it / 12 else -it / 12
                }) togetherWith fadeOut(tween(140))
            },
            label = "tabContent",
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { current ->
            when (current) {
                PullTab.PULL -> PullScreen(
                    vm = vm,
                    onOpenLibrary = { tabOrdinal = PullTab.LIBRARY.ordinal }
                )

                PullTab.LIBRARY -> LibraryScreen(
                    vm = vm,
                    onGoPull = { tabOrdinal = PullTab.PULL.ordinal }
                )

                PullTab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
}
