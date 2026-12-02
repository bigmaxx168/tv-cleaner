package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.InfoRow
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.ThinBar
import dev.cleantv.ui.TopBar

@Composable
fun StorageScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.storage == null) vm.refreshStorage()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Storage",
            subtitle = "What the TV is holding on to",
            onBack = { vm.back() },
            trailing = {
                IconButton(onClick = { vm.refreshStorage() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            CalmCard {
                val storage = state.storage
                if (storage == null) {
                    Body(if (state.storageLoading) "Reading from the TV…" else "Storage could not be read.")
                } else {
                    Text(
                        text = formatBytes(storage.freeBytes),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "free of ${formatBytes(storage.totalBytes)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    ThinBar(progress = storage.usedFraction, modifier = Modifier.height(10.dp))
                    Spacer(Modifier.height(16.dp))
                    InfoRow("Used", formatBytes(storage.usedBytes))
                    InfoRow("Free", formatBytes(storage.freeBytes))
                    InfoRow("Total", formatBytes(storage.totalBytes))
                }
            }

            Spacer(Modifier.height(14.dp))

            CalmCard {
                Text(
                    text = "Clear temporary files",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Body(
                    "Apps keep caches to load faster. Clearing them frees space and deletes nothing you " +
                        "can see — apps rebuild their caches as you use them.",
                )
                Spacer(Modifier.height(14.dp))
                SecondaryAction(
                    text = "Clear caches",
                    icon = Icons.Rounded.Delete,
                    onClick = { vm.clearCaches() },
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Why space disappears")
            Spacer(Modifier.height(6.dp))
            Body(
                "Streaming apps and the Play Store keep downloads and updates on the TV. If space stays low, " +
                    "the Apps screen is the place to switch off things you never open.",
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
