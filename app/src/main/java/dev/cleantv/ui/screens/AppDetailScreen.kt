package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.Risk
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.InfoRow
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar

@Composable
fun AppDetailScreen(state: AppState, vm: CleanTvViewModel) {
    val app = state.appDetail
    if (app == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(title = "App", onBack = { vm.back() })
            Body("That app is no longer in the list.", modifier = Modifier.padding(20.dp))
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = app.label, subtitle = app.pkg, onBack = { vm.back() })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            CalmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    StatusPill(if (app.enabled) "On" else "Off", if (app.enabled) Tone.Good else Tone.Neutral)
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    RiskBadge(app.risk)
                    Spacer(Modifier.width(8.dp))
                    StatusPill(if (app.system) "Preinstalled" else "You installed", Tone.Neutral)
                }
                if (app.note != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = app.note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            CalmCard {
                SectionLabel("Details")
                Spacer(Modifier.height(6.dp))
                if (state.appDetailLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Body("Reading from the TV…")
                    }
                } else {
                    val details = state.appDetails
                    InfoRow("Package", app.pkg)
                    InfoRow("Version", details?.versionName ?: "—")
                    InfoRow("Installed by", details?.installer ?: "—")
                    InfoRow("First installed", details?.firstInstall ?: "—")
                    InfoRow("Size", details?.sizeBytes?.let(::formatBytes) ?: "—")
                    if (details?.apkPath != null) {
                        InfoRow("File", details.apkPath)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            PrimaryAction(
                text = when {
                    app.risk == Risk.CORE -> "TV Cleaner keeps this one on"
                    app.enabled -> "Switch this app off"
                    else -> "Switch this app back on"
                },
                onClick = { vm.toggleApp(app) },
                enabled = app.risk != Risk.CORE,
            )
            Spacer(Modifier.height(10.dp))
            SecondaryAction(
                text = "Save the app file on this phone",
                icon = Icons.Rounded.Download,
                onClick = { vm.saveApkToPhone(app) },
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel("What switching off does")
            Spacer(Modifier.height(6.dp))
            Body(
                if (app.risk == Risk.CORE) {
                    "This app is part of how the TV draws itself or how it can be recovered, so TV Cleaner " +
                        "does not switch it off. Everything else on this screen still works."
                } else {
                    "The app stays installed but disappears from the home screen and stops running. " +
                        "Nothing is deleted, and the switch above puts it back at any time."
                },
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> String.format("%.1f GB", bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> String.format("%.0f MB", bytes / 1_000_000.0)
    bytes >= 1_000L -> String.format("%.0f KB", bytes / 1_000.0)
    else -> "$bytes B"
}
