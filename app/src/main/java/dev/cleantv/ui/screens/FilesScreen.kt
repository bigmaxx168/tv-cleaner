package dev.cleantv.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.ChoicePill
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val destinations = listOf(
    "Download" to "/sdcard/Download",
    "Movies" to "/sdcard/Movies",
    "Pictures" to "/sdcard/Pictures",
    "Docs" to "/sdcard/Documents",
)

@Composable
fun FilesScreen(state: AppState, vm: CleanTvViewModel) {
    var destination by rememberSaveable { mutableStateOf(destinations.first().second) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) vm.sendFiles(uris, destination)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Send files",
            subtitle = "From this phone to the TV",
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
                Text(
                    text = "Where should it land?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Body("Files go into a folder the TV can already see. No app needs to be installed.")
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    destinations.forEach { (label, path) ->
                        ChoicePill(
                            text = label,
                            selected = destination == path,
                            onClick = { destination = path },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryAction(
                    text = "Choose files",
                    icon = Icons.Rounded.Upload,
                    onClick = { picker.launch(arrayOf("*/*")) },
                )
                Spacer(Modifier.height(8.dp))
                Body("You can pick several files at once. Large videos take a while over Wi-Fi.")
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Recently sent")
            Spacer(Modifier.height(8.dp))

            if (state.recentSends.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Folder,
                    title = "Nothing sent yet",
                    body = "Files you send will be listed here, with the folder they went into.",
                )
            } else {
                state.recentSends.forEach { file ->
                    CalmCard(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = file.remotePath,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
                                .format(Date(file.sentAt)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
