package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.data.BackupSummary
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.ConfirmDialog
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupsScreen(state: AppState, vm: CleanTvViewModel) {
    var pendingRestore by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDelete by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.refreshBackups() }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Backups",
            subtitle = "Saved on this phone, not on the TV",
            onBack = { vm.back() },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        ) {
            item {
                CalmCard {
                    Text(
                        text = "A backup records which apps are on, the home screen, and the DNS setting. " +
                            "It is a snapshot, not a copy of the apps themselves.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryAction(
                        text = "Save a backup now",
                        icon = Icons.Rounded.Backup,
                        onClick = { vm.createBackup() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Body(
                        "TV Cleaner saves one automatically before it switches the first app off, so there is " +
                            "always something to go back to.",
                    )
                }
                Spacer(Modifier.height(20.dp))
                SectionLabel("On this phone")
                Spacer(Modifier.height(8.dp))
            }

            if (state.backups.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Backup,
                        title = "No backups yet",
                        body = "Save one before you start changing things. It takes a few seconds.",
                    )
                }
            } else {
                items(state.backups, key = { it.id }) { backup ->
                    BackupCard(
                        backup = backup,
                        onRestore = { pendingRestore = backup.id },
                        onDelete = { pendingDelete = backup.id },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    if (pendingRestore != null) {
        val id = pendingRestore!!
        ConfirmDialog(
            title = "Put the TV back?",
            body = "Every app in this backup goes back to the state it had when the backup was taken. " +
                "Apps you switched off since then will be switched back on.",
            confirmLabel = "Restore",
            onConfirm = {
                pendingRestore = null
                vm.restoreBackup(id)
            },
            onDismiss = { pendingRestore = null },
        )
    }

    if (pendingDelete != null) {
        val id = pendingDelete!!
        ConfirmDialog(
            title = "Delete this backup?",
            body = "The record is removed from this phone. Nothing changes on the TV.",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                vm.deleteBackup(id)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun BackupCard(backup: BackupSummary, onRestore: () -> Unit, onDelete: () -> Unit) {
    CalmCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
                        .format(Date(backup.createdAt)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${backup.deviceLabel} · ${backup.host}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete backup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        StatusPill(
            text = if (backup.disabledCount == 0) {
                "All ${backup.total} apps on"
            } else {
                "${backup.disabledCount} of ${backup.total} off"
            },
            tone = Tone.Neutral,
        )
        Spacer(Modifier.height(14.dp))
        SecondaryAction(text = "Restore this backup", onClick = onRestore)
    }
}
