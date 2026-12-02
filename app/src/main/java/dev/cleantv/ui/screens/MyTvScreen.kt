package dev.cleantv.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.Screen
import dev.cleantv.ui.ActionTile
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.GlyphPlate
import dev.cleantv.ui.InfoRow
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.TileGrid
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy
import java.io.File

/** What the TV looks like right now, plus the handful of things worth doing from here. */
@Composable
fun MyTvScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.screenshot == null) vm.captureScreenshot()
        if (state.apps.isEmpty()) vm.refreshApps(silent = true)
        if (state.home == null) vm.refreshLook(silent = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "My TV",
            subtitle = state.device?.title ?: "Your TV",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Tidy.Raise)
                    .padding(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Tidy.Backdrop),
                    contentAlignment = Alignment.Center,
                ) {
                    val shot = state.screenshot
                    val bitmap = remember(shot?.path, shot?.lastModified()) { shot?.let { decode(it) } }
                    when {
                        bitmap != null -> Image(
                            bitmap = bitmap,
                            contentDescription = "A picture of the TV's screen",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                        state.screenshotLoading -> CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = Tidy.Blue,
                        )
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlyphPlate(icon = Icons.Rounded.Tv, size = 48, tint = Tidy.Faint, plate = Tidy.Card)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No picture yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Tidy.Muted,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            SecondaryAction(
                text = if (state.screenshotLoading) "Taking a picture…" else "Take a fresh picture",
                onClick = { vm.captureScreenshot() },
                icon = Icons.Rounded.Refresh,
                enabled = !state.screenshotLoading,
            )

            Spacer(Modifier.height(20.dp))
            SectionLabel("This TV")
            Spacer(Modifier.height(6.dp))
            CalmCard {
                val device = state.device
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = device?.title ?: "Your TV",
                            style = MaterialTheme.typography.titleLarge,
                            color = Tidy.Ink,
                        )
                        Text(
                            text = device?.androidLabel ?: "Android",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Tidy.Muted,
                        )
                    }
                    if (state.connected) StatusPill("Connected", Tone.Good) else StatusPill("Offline", Tone.Bad)
                }
                Spacer(Modifier.height(10.dp))
                InfoRow("Address", device?.let { "${it.host}:${it.port}" } ?: "—")
                InfoRow("Serial", device?.serial.orEmpty().ifBlank { "—" })
                InfoRow(
                    "Apps",
                    if (state.appsLoading) "Reading…" else "${state.apps.size} installed, " +
                        "${state.apps.count { !it.enabled }} off",
                )
                InfoRow(
                    "Home",
                    state.home?.let { home ->
                        when {
                            home.oursIsHome -> "TV Cleaner Home"
                            home.currentHomePkg == null -> "The TV's own"
                            else -> state.launchers.firstOrNull { it.pkg == home.currentHomePkg }?.label
                                ?: state.apps.firstOrNull { it.pkg == home.currentHomePkg }?.label
                                ?: home.currentHomePkg
                        }
                    } ?: "—",
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Do something")
            Spacer(Modifier.height(8.dp))
            TileGrid(
                tiles = listOf(
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.SettingsRemote,
                            title = "Remote",
                            subtitle = "Buttons and typing",
                            onClick = { vm.open(Screen.Remote) },
                            modifier = modifier,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Apps,
                            title = "Apps",
                            subtitle = "What is installed",
                            onClick = { vm.open(Screen.Apps) },
                            modifier = modifier,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Storage,
                            title = "Storage",
                            subtitle = "Space and caches",
                            onClick = { vm.open(Screen.Storage) },
                            modifier = modifier,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Tv,
                            title = "Home screen",
                            subtitle = "Look and launcher",
                            onClick = { vm.open(Screen.Look) },
                            modifier = modifier,
                        )
                    },
                ),
            )

            Spacer(Modifier.height(16.dp))
            Body(
                "The picture is taken on the TV and sent to this phone. It is kept only until you close the app.",
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun decode(file: File): ImageBitmap? = runCatching {
    val options = BitmapFactory.Options().apply { inSampleSize = 2 }
    BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
}.getOrNull()
