package dev.cleantv.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.TvApp
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TopBar

private object Keys {
    const val UP = 19
    const val DOWN = 20
    const val LEFT = 21
    const val RIGHT = 22
    const val CENTER = 23
    const val BACK = 4
    const val HOME = 3
    const val RECENTS = 187
    const val VOLUME_UP = 24
    const val VOLUME_DOWN = 25
    const val MUTE = 164
    const val POWER = 26
    const val PLAY_PAUSE = 85
}

@Composable
fun RemoteScreen(state: AppState, vm: CleanTvViewModel) {
    var text by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (state.launchable.isEmpty()) vm.refreshLaunchable()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Remote",
            subtitle = state.device?.title ?: "Your TV",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(268.dp),
                ) {}
                Box(modifier = Modifier.fillMaxSize()) {
                    PadButton(Icons.Rounded.KeyboardArrowUp, "Up", Modifier.align(Alignment.TopCenter)) {
                        vm.sendKey(Keys.UP)
                    }
                    PadButton(Icons.Rounded.KeyboardArrowDown, "Down", Modifier.align(Alignment.BottomCenter)) {
                        vm.sendKey(Keys.DOWN)
                    }
                    PadButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left", Modifier.align(Alignment.CenterStart)) {
                        vm.sendKey(Keys.LEFT)
                    }
                    PadButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right", Modifier.align(Alignment.CenterEnd)) {
                        vm.sendKey(Keys.RIGHT)
                    }
                    CenterButton(Modifier.align(Alignment.Center)) { vm.sendKey(Keys.CENTER) }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.weight(1f)) { vm.sendKey(Keys.BACK) }
                WideButton(Icons.Rounded.Home, "Home", Modifier.weight(1f)) { vm.sendKey(Keys.HOME) }
                WideButton(Icons.Rounded.Apps, "Recents", Modifier.weight(1f)) { vm.sendKey(Keys.RECENTS) }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(Icons.AutoMirrored.Rounded.VolumeUp, "Volume +", Modifier.weight(1f)) { vm.sendKey(Keys.VOLUME_UP) }
                WideButton(Icons.AutoMirrored.Rounded.VolumeOff, "Mute", Modifier.weight(1f)) { vm.sendKey(Keys.MUTE) }
                WideButton(Icons.AutoMirrored.Rounded.VolumeUp, "Volume −", Modifier.weight(1f)) { vm.sendKey(Keys.VOLUME_DOWN) }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(Icons.Rounded.PlayArrow, "Play", Modifier.weight(1f)) { vm.sendKey(Keys.PLAY_PAUSE) }
                WideButton(Icons.Rounded.Pause, "Pause", Modifier.weight(1f)) { vm.sendKey(Keys.PLAY_PAUSE) }
                WideButton(Icons.Rounded.PowerSettingsNew, "Power", Modifier.weight(1f)) { vm.sendKey(Keys.POWER) }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Type on the TV")
            Spacer(Modifier.height(8.dp))

            CalmCard {
                Text(
                    text = "Send text to the search box",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Body("Open a search field on the TV first, then send the words from here.")
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("What to type") },
                        leadingIcon = { Icon(Icons.Rounded.Keyboard, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                vm.sendText(text)
                                text = ""
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    IconButton(
                        onClick = {
                            vm.sendText(text)
                            text = ""
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send text",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            if (state.launchable.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel("Open an app")
                Spacer(Modifier.height(8.dp))
                state.launchable.take(10).forEach { app ->
                    LaunchRow(app) { vm.launchOnTv(app.pkg) }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PadButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(64.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
private fun CenterButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .size(96.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "OK",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WideButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .height(66.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LaunchRow(app: TvApp, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = app.pkg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Open ${app.label}",
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
