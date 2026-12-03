package dev.cleantv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.cleantv.AppFilter
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.Screen
import dev.cleantv.ui.ActionTile
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.GlyphPlate
import dev.cleantv.ui.SectionTitle
import dev.cleantv.ui.SmallAction
import dev.cleantv.ui.StatChip
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.TextLink
import dev.cleantv.ui.ThinBar
import dev.cleantv.ui.TileGrid
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.cardShadow
import dev.cleantv.ui.theme.Tidy
import java.time.LocalTime

@Composable
fun HomeScreen(state: AppState, vm: CleanTvViewModel) {
    val device = state.device
    val total = state.apps.size
    val off = state.apps.count { !it.enabled }
    val on = total - off

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "TV Cleaner",
            subtitle = listOfNotNull(
                device?.title,
                device?.let { "${it.host}:${it.port}" },
            ).joinToString(" \u00B7 ").ifBlank { "Not connected yet" },
            trailing = {
                StatusPill(
                    text = if (state.connected) "Connected" else "Offline",
                    tone = if (state.connected) Tone.Good else Tone.Bad,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(18.dp))

            Text(
                text = greeting(),
                style = MaterialTheme.typography.displaySmall,
                color = Tidy.Ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    !state.connected -> "Connect to your TV to begin."
                    total == 0 -> "Reading what is installed on your TV..."
                    off == 0 -> "Your TV is connected and nothing is switched off."
                    else -> "Your TV is connected and $off ${plural(off, "app is", "apps are")} switched off."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Tidy.Muted,
            )

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(
                    icon = Icons.Rounded.Apps,
                    value = if (total == 0) "-" else total.toString(),
                    label = "Apps",
                    modifier = Modifier.weight(1f),
                    tint = Tidy.BlueInk,
                    plate = Tidy.BlueSoft,
                )
                StatChip(
                    icon = Icons.Rounded.PowerSettingsNew,
                    value = if (total == 0) "-" else off.toString(),
                    label = "Off",
                    modifier = Modifier.weight(1f),
                    tint = Tidy.AmberInk,
                    plate = Tidy.Amber,
                )
                StatChip(
                    icon = Icons.Rounded.Backup,
                    value = state.backups.size.toString(),
                    label = "Backups",
                    modifier = Modifier.weight(1f),
                    tint = Tidy.VioletInk,
                    plate = Tidy.VioletSoft,
                )
                StatChip(
                    icon = Icons.Rounded.Folder,
                    value = state.recentSends.size.toString(),
                    label = "Files",
                    modifier = Modifier.weight(1f),
                    tint = Tidy.Pink,
                    plate = Tidy.PinkSoft,
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionTitle("Your TV")
            Spacer(Modifier.height(10.dp))

            HeroCard(
                total = total,
                on = on,
                off = off,
                connected = state.connected,
                onReview = {
                    vm.setAppFilter(if (off > 0) AppFilter.Disabled else AppFilter.All)
                    vm.open(Screen.Apps)
                },
                onClean = { vm.openClean() },
                onConnect = { vm.open(Screen.Connect) },
            )

            Spacer(Modifier.height(22.dp))
            SectionTitle("Everything else")
            Spacer(Modifier.height(10.dp))

            TileGrid(
                tiles = listOf(
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.SmartDisplay,
                            title = "YouTube+",
                            subtitle = "Ad-free YouTube",
                            badge = if (state.youtube?.installed == true) "On the TV" else "TizenTube",
                            onClick = { vm.openYoutube() },
                            modifier = modifier,
                            tint = Tidy.Pink,
                            plate = Tidy.PinkSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Tv,
                            title = "My TV",
                            subtitle = "The screen right now",
                            badge = "Live picture",
                            onClick = { vm.openMyTv() },
                            modifier = modifier,
                            tint = Tidy.BlueInk,
                            plate = Tidy.BlueSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Apps,
                            title = "Apps",
                            subtitle = "What is installed",
                            badge = if (total == 0) null else "$total installed",
                            onClick = { vm.open(Screen.Apps) },
                            modifier = modifier,
                            tint = Tidy.LimeInk,
                            plate = Tidy.LimeSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.SettingsRemote,
                            title = "Remote",
                            subtitle = "Buttons and typing",
                            badge = "D-pad",
                            onClick = { vm.open(Screen.Remote) },
                            modifier = modifier,
                            tint = Tidy.VioletInk,
                            plate = Tidy.VioletSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Home,
                            title = "Home screen",
                            subtitle = "A calmer launcher",
                            badge = if (state.themes.isEmpty()) null else "${state.themes.size} looks",
                            onClick = { vm.open(Screen.Look) },
                            modifier = modifier,
                            tint = Tidy.AmberInk,
                            plate = Tidy.Amber,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Folder,
                            title = "Send files",
                            subtitle = "A file to the TV",
                            badge = "Download \u00B7 Movies",
                            onClick = { vm.open(Screen.Files) },
                            modifier = modifier,
                            tint = Tidy.Pink,
                            plate = Tidy.PinkSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Storage,
                            title = "Storage",
                            subtitle = "Space and caches",
                            badge = "Free space",
                            onClick = { vm.open(Screen.Storage) },
                            modifier = modifier,
                            tint = Tidy.Aqua,
                            plate = Tidy.AquaSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Dns,
                            title = "DNS filter",
                            subtitle = "Block ads",
                            badge = "Ads",
                            onClick = { vm.open(Screen.Dns) },
                            modifier = modifier,
                            tint = Tidy.GreenInk,
                            plate = Tidy.GreenSoft,
                        )
                    },
                    { modifier ->
                        ActionTile(
                            icon = Icons.Rounded.Upload,
                            title = "Copy an app",
                            subtitle = "From this phone",
                            badge = "From this phone",
                            onClick = { vm.open(Screen.CopyApp) },
                            modifier = modifier,
                            tint = Tidy.Orange,
                            plate = Tidy.OrangeSoft,
                        )
                    },
                ),
            )

            Spacer(Modifier.height(18.dp))

            CalmCard(containerColor = Tidy.Violet, padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x2EFFFFFF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Everything can be undone",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "A snapshot of every app, the home screen and the DNS setting is saved on this " +
                        "phone. Any of them can be put back in one go.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xD9FFFFFF),
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallAction(
                        text = if (state.backups.isEmpty()) "Save a backup" else "Open backups",
                        onClick = { vm.open(Screen.Backups) },
                        dark = false,
                    )
                    Spacer(Modifier.weight(1f))
                    if (state.backups.isNotEmpty()) {
                        Text(
                            text = "${state.backups.size} on this phone",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xB3FFFFFF),
                        )
                    }
                }
            }

            if (state.reappeared.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                CalmCard(containerColor = Tidy.Amber) {
                    Text(
                        text = "${state.reappeared.size} ${plural(state.reappeared.size, "app", "apps")} came back on",
                        style = MaterialTheme.typography.titleMedium,
                        color = Tidy.AmberInk,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "These were off in your last backup and are on again - an update or the TV " +
                            "itself switched them back.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Tidy.AmberInk,
                    )
                    Spacer(Modifier.height(4.dp))
                    TextLink(
                        text = "Review them",
                        onClick = { vm.open(Screen.Apps) },
                        color = Tidy.AmberInk,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Switching an app off only hides it. Nothing is deleted.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Tidy.Faint,
                    modifier = Modifier.weight(1f),
                )
                TextLink(
                    text = "Disconnect",
                    onClick = { vm.disconnect() },
                    color = Tidy.Muted,
                )
            }

            Spacer(Modifier.height(26.dp))
        }
    }
}

/**
 * The one loud card: how much of the TV is still switched on, and the single next thing to do.
 * Lime while a TV is connected, a plain plate when there is nothing to talk to.
 */
@Composable
private fun HeroCard(
    total: Int,
    on: Int,
    off: Int,
    connected: Boolean,
    onReview: () -> Unit,
    onClean: () -> Unit,
    onConnect: () -> Unit,
) {
    val tidy = off > 0
    val container = if (connected) Tidy.Lime else Tidy.Raise
    val ink = if (connected) Tidy.LimeInk else Tidy.Ink
    val mark: ImageVector = when {
        !connected -> Icons.Rounded.Tv
        tidy -> Icons.Rounded.PowerSettingsNew
        else -> Icons.Rounded.Apps
    }
    val title = when {
        !connected -> "No TV connected"
        total == 0 -> "Reading your TV"
        tidy -> "$off ${plural(off, "app is", "apps are")} switched off"
        else -> "All $total apps are on"
    }
    val body = when {
        !connected -> "Connect over your Wi-Fi and approve the prompt on the TV. It takes a moment."
        total == 0 -> "The list of installed apps is on its way."
        tidy -> "They stay installed and disappear from the home screen. Switch any of them back on in a tap."
        else -> "Nothing is hidden. When you find something you never open, switch it off here."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(12.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .then(if (connected) Modifier else Modifier.border(1.dp, Tidy.Line, RoundedCornerShape(22.dp)))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphPlate(
                icon = mark,
                size = 42,
                tint = if (connected) Tidy.Ink else Tidy.BlueInk,
                plate = if (connected) Color(0x4DFFFFFF) else Tidy.BlueSoft,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (connected) "Right now" else "Not connected",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (connected) Tidy.LimeInk.copy(alpha = 0.7f) else Tidy.Muted,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = if (connected) Tidy.LimeInk.copy(alpha = 0.82f) else Tidy.Muted,
        )

        if (connected && total > 0) {
            Spacer(Modifier.height(14.dp))
            ThinBar(
                progress = on.toFloat() / total,
                color = Tidy.Ink,
                track = if (connected) Color(0x38000000) else Tidy.Raise,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$on of $total still on",
                style = MaterialTheme.typography.labelSmall,
                color = if (connected) Tidy.LimeInk.copy(alpha = 0.7f) else Tidy.Muted,
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmallAction(
                text = when {
                    !connected -> "Connect"
                    tidy -> "See what is off"
                    else -> "Review apps"
                },
                onClick = if (connected) onReview else onConnect,
                dark = true,
            )
            if (connected && total > 0) {
                Spacer(Modifier.width(10.dp))
                SmallAction(
                    text = "Clean",
                    onClick = onClean,
                    dark = false,
                )
            }
        }
    }
}

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Still up?"
    }
}

private fun plural(count: Int, one: String, many: String): String = if (count == 1) one else many
