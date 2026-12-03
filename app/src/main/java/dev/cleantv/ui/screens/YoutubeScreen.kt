package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.YoutubePlus
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.GlyphPlate
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy

/**
 * YouTube+, the open-source YouTube client, installed from a pinned GitHub release.
 *
 * The download happens on the phone and the file is checked before it is sent, so nothing is
 * installed on the TV that this screen did not name. The TV's own YouTube is never touched.
 */
@Composable
fun YoutubeScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.youtube == null) vm.refreshYoutube(silent = true)
    }

    val youtube = state.youtube
    val installed = youtube?.installed == true
    val size = youtube?.asset?.size ?: "80 MB"

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "YouTube+",
            subtitle = "Ad-free YouTube on the TV",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            CalmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphPlate(
                        icon = Icons.Rounded.SmartDisplay,
                        size = 44,
                        tint = Tidy.Pink,
                        plate = Tidy.PinkSoft,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "YouTube+",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "TizenTube · not from Google",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = when {
                            state.youtubeLoading -> "Checking"
                            installed -> "On the TV"
                            else -> "Not installed"
                        },
                        tone = if (installed) Tone.Good else Tone.Neutral,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Body(
                    "The YouTube you already know — sign-in, subscriptions, the TV remote — with the " +
                        "ads and the sponsored segments taken out. It is open source, and it sits next to " +
                        "the TV's own YouTube rather than replacing it.",
                )
            }

            Spacer(Modifier.height(14.dp))
            CalmCard {
                Fact("Version", if (installed) youtube?.versionName ?: YoutubePlus.VERSION else YoutubePlus.VERSION)
                Fact("Download", "$size on this phone")
                Fact("Licence", YoutubePlus.LICENSE)
                Fact("Source", "github.com/reisxd/TizenTubeCobalt")
            }

            Spacer(Modifier.height(18.dp))
            if (installed) {
                PrimaryAction(
                    text = "Open on the TV",
                    onClick = { vm.openYoutubePlus() },
                    icon = Icons.Rounded.OpenInNew,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryAction(
                    text = "Remove YouTube+ from the TV",
                    onClick = { vm.askToRemoveYoutube() },
                )
            } else {
                PrimaryAction(
                    text = "Install YouTube+",
                    onClick = { vm.askForYoutubePlus() },
                    icon = Icons.Rounded.Download,
                    enabled = state.connected,
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel(if (installed) "Good to know" else "Before you install")
            Spacer(Modifier.height(8.dp))
            Body(
                "The file is downloaded on this phone and then sent to the TV, so it uses your phone's " +
                    "data, not the TV's. The TV still needs internet to play video.",
            )
            Spacer(Modifier.height(10.dp))
            Body(
                "Signing in happens on the TV: open YouTube+ there and follow the code on screen with " +
                    "your phone or a browser.",
            )
            Spacer(Modifier.height(10.dp))
            Body(
                "The TV's own YouTube stays installed. If you want only one, switch the other off in " +
                    "Clean up — it can be switched back on at any time.",
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
