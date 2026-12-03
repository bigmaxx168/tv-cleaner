package dev.cleantv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.cleantv.tv.LightLaunchers
import dev.cleantv.ui.BannerHost
import dev.cleantv.ui.BusyOverlay
import dev.cleantv.ui.ConfirmDialog
import dev.cleantv.ui.ScreenSheet
import dev.cleantv.ui.cardShadow
import dev.cleantv.ui.screens.AppDetailScreen
import dev.cleantv.ui.screens.AppsScreen
import dev.cleantv.ui.screens.BackupsScreen
import dev.cleantv.ui.screens.CleanScreen
import dev.cleantv.ui.screens.ConnectScreen
import dev.cleantv.ui.screens.CopyAppScreen
import dev.cleantv.ui.screens.DnsScreen
import dev.cleantv.ui.screens.FilesScreen
import dev.cleantv.ui.screens.HomeScreen
import dev.cleantv.ui.screens.LauncherScreen
import dev.cleantv.ui.screens.LookScreen
import dev.cleantv.ui.screens.MyTvScreen
import dev.cleantv.ui.screens.RemoteScreen
import dev.cleantv.ui.screens.StorageScreen
import dev.cleantv.ui.screens.YoutubeScreen
import dev.cleantv.ui.theme.CleanTvTheme
import dev.cleantv.ui.theme.Tidy

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always light, so the system bars take dark icons whatever the phone's theme is.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            CleanTvTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CleanTvRoot()
                }
            }
        }
    }
}

@Composable
private fun CleanTvRoot() {
    val vm: CleanTvViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()

    BackHandler(enabled = state.stack.isNotEmpty() || state.screen != Screen.Home) {
        vm.back()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
    ) {
        ScreenSheet {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    (slideInHorizontally { it / 8 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 12 } + fadeOut())
                },
                label = "screen",
            ) { screen ->
                when (screen) {
                    Screen.Connect -> ConnectScreen(state, vm)
                    Screen.Home -> HomeScreen(state, vm)
                    Screen.Apps -> AppsScreen(state, vm)
                    Screen.Clean -> CleanScreen(state, vm)
                    is Screen.AppDetail -> AppDetailScreen(state, vm)
                    Screen.Remote -> RemoteScreen(state, vm)
                    Screen.Files -> FilesScreen(state, vm)
                    Screen.Storage -> StorageScreen(state, vm)
                    Screen.Launcher -> LauncherScreen(state, vm)
                    Screen.Look -> LookScreen(state, vm)
                    Screen.MyTv -> MyTvScreen(state, vm)
                    Screen.Dns -> DnsScreen(state, vm)
                    Screen.CopyApp -> CopyAppScreen(state, vm)
                    Screen.Backups -> BackupsScreen(state, vm)
                    Screen.Youtube -> YoutubeScreen(state, vm)
                }
            }
        }

        state.connectProgress?.let { progress ->
            ConnectOverlay(title = progress.title, detail = progress.detail)
        }

        state.busy?.let { busy ->
            BusyOverlay(busy)
        }

        BannerHost(banner = state.banner, onDismiss = vm::dismissBanner)
    }

    if (state.pendingDisable != null) {
        ConfirmDialog(
            title = "Save a backup first?",
            body = "This is the first change on this TV. TV Cleaner will record every app's current state " +
                "so you can undo everything later. It takes a few seconds.",
            confirmLabel = "Back up, then switch off",
            dismissLabel = "Cancel",
            onConfirm = { vm.confirmDisableWithBackup() },
            onDismiss = { vm.cancelPendingDisable() },
        )
    }

    if (state.pendingClean) {
        ConfirmDialog(
            title = "Save a backup first?",
            body = "This is the first change on this TV. TV Cleaner will record every app's current " +
                "state so you can undo everything later. It takes a few seconds.",
            confirmLabel = "Back up, then clean",
            dismissLabel = "Cancel",
            onConfirm = { vm.confirmCleanWithBackup() },
            onDismiss = { vm.cancelPendingClean() },
        )
    }

    if (state.pendingSetUpHome != null) {
        ConfirmDialog(
            title = "Make it the home screen?",
            body = "TV Cleaner Home will open when the TV starts and when you press Home, with the " +
                "look you picked. The TV's own launcher stays installed - if this TV insists on it, " +
                "that one is switched off and can be switched back on from here at any time.",
            confirmLabel = "Make it the home screen",
            dismissLabel = "Not now",
            onConfirm = { vm.confirmSetUpHome() },
            onDismiss = { vm.cancelSetUpHome() },
        )
    }

    state.pendingLight?.let { id ->
        val launcher = LightLaunchers.find(id)
        if (launcher != null) {
            val installed = launcher.pkg in state.lightInstalled
            ConfirmDialog(
                title = "Switch the TV's home screen?",
                body = if (installed) {
                    "${launcher.name} is already on the TV. It will open when the TV starts and when " +
                        "you press Home. The TV's own launcher stays installed."
                } else {
                    "TV Cleaner will download ${launcher.name} (${launcher.size}) from GitHub on this " +
                        "phone, install it on the TV and open it when you press Home. The TV's own launcher " +
                        "stays installed - if this TV insists on it, that one is switched off and can be " +
                        "switched back on from this screen."
                },
                confirmLabel = if (installed) "Switch to ${launcher.name}" else "Install and switch",
                dismissLabel = "Not now",
                onConfirm = { vm.confirmLight() },
                onDismiss = { vm.cancelLight() },
            )
        }
    }

    if (state.pendingHandover) {
        ConfirmDialog(
            title = "Make TV Cleaner Home the home screen?",
            body = "The TV will open TV Cleaner Home when it starts and when you press Home. " +
                "If this TV insists on its own launcher, TV Cleaner will switch that one off — you can " +
                "switch it back on from this screen at any time.",
            confirmLabel = "Change the home screen",
            dismissLabel = "Not now",
            onConfirm = { vm.handOverHome() },
            onDismiss = { vm.cancelHandover() },
        )
    }

    if (state.pendingUninstallHome) {
        ConfirmDialog(
            title = "Go back to the TV's own home screen?",
            body = "TV Cleaner Home will be removed and the TV's own launcher switched back on. " +
                "Apps you switched off stay switched off.",
            confirmLabel = "Put the TV's launcher back",
            dismissLabel = "Keep TV Cleaner Home",
            onConfirm = { vm.uninstallHome() },
            onDismiss = { vm.cancelUninstallHome() },
        )
    }

    if (state.pendingYoutubePlus) {
        val size = state.youtube?.asset?.size ?: "80 MB"
        ConfirmDialog(
            title = "Install YouTube+ on the TV?",
            body = "This phone downloads TizenTube ($size) from GitHub and sends it to the TV. " +
                "It is the open-source YouTube client with the ads removed, not an app from Google. " +
                "The TV's own YouTube stays installed.",
            confirmLabel = "Download and install",
            dismissLabel = "Not now",
            onConfirm = { vm.confirmYoutubePlus() },
            onDismiss = { vm.cancelYoutubePlus() },
        )
    }

    if (state.pendingRemoveYoutube) {
        ConfirmDialog(
            title = "Remove YouTube+ from the TV?",
            body = "The app is uninstalled from the TV. Your sign-in and watch history inside it go " +
                "with it — the TV's own YouTube is not affected.",
            confirmLabel = "Remove it",
            dismissLabel = "Keep it",
            onConfirm = { vm.removeYoutubePlus() },
            onDismiss = { vm.cancelRemoveYoutube() },
        )
    }
}

@Composable
private fun ConnectOverlay(title: String, detail: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCCECECF1)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(28.dp)
                .cardShadow(24.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Tidy.Card)
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp,
                color = Tidy.Ink,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Tidy.Ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = Tidy.Muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
