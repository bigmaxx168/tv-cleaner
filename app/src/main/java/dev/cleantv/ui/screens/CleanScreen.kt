package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.DebloatSuggestion
import dev.cleantv.tv.DebloatTarget
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TextLink
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy

/**
 * The short list of preinstalled apps worth losing, with a tick beside each one.
 *
 * Nothing happens until the button at the bottom is pressed, and nothing is ever
 * uninstalled — every row here is a package the TV can switch back on in a tap.
 */
@Composable
fun CleanScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.apps.isEmpty()) vm.refreshApps(silent = true)
    }

    val suggestions = dev.cleantv.tv.Debloat.suggestions(state.apps, state.home?.currentHomePkg)
    val picked = state.cleanPicked
        ?: suggestions.filter { it.onByDefault }.map { it.app.pkg }.toSet()
    val total = suggestions.size
    val chosen = suggestions.count { it.app.pkg in picked }

    val subtitle = when {
        state.apps.isEmpty() -> "Reading the list from the TV"
        total == 0 -> "Nothing to clean up"
        else -> "$total ${if (total == 1) "app" else "apps"} could go"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = "Clean up", subtitle = subtitle, onBack = { vm.back() })

        if (state.appsLoading && state.apps.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                CalmCard(padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                    Text(
                        text = "Preinstalled apps you probably never open",
                        style = MaterialTheme.typography.titleMedium,
                        color = Tidy.Ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    Body(
                        "These came with the TV. Switching one off hides it and frees it from " +
                            "running in the background. Nothing is deleted, and every one of them " +
                            "can be switched back on.",
                    )
                }
            }

            if (state.cleanDone.isNotEmpty()) {
                item {
                    CalmCard(containerColor = Tidy.VioletSoft, padding = PaddingValues(18.dp)) {
                        Text(
                            text = "${state.cleanDone.size} ${if (state.cleanDone.size == 1) "app is" else "apps are"} off",
                            style = MaterialTheme.typography.titleMedium,
                            color = Tidy.VioletInk,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Changed your mind? Put them all back in one go.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Tidy.VioletInk.copy(alpha = 0.8f),
                        )
                        Spacer(Modifier.height(12.dp))
                        SecondaryAction(
                            text = "Switch them back on",
                            onClick = { vm.undoClean() },
                            enabled = !state.cleanRunning,
                        )
                    }
                }
            }

            if (total == 0 && !state.appsLoading) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Nothing to clean up",
                        body = if (state.apps.isEmpty()) {
                            "The TV did not return its app list. Try again in a moment."
                        } else {
                            "Every preinstalled app on this TV is either one you might use or " +
                                "already switched off."
                        },
                    )
                }
            }

            DebloatTarget.Group.entries.forEach { group ->
                val rows = suggestions.filter { it.group == group }
                if (rows.isNotEmpty()) {
                    item(key = "head-${group.name}") {
                        Spacer(Modifier.height(6.dp))
                        SectionLabel(group.title)
                    }
                    items(rows, key = { it.app.pkg }) { row ->
                        CleanRow(
                            row = row,
                            checked = row.app.pkg in picked,
                            onToggle = { vm.toggleCleanPick(row.app.pkg) },
                        )
                    }
                }
            }

            if (total > 0) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Body(
                        "Switching an app off does not delete it. The TV keeps it on disk and " +
                            "you can switch it back on from Apps at any time.",
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        if (total > 0) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextLink(text = "Pick all", onClick = { vm.pickAllClean() })
                    TextLink(text = "None", onClick = { vm.pickNoClean() })
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "$chosen of $total picked",
                        style = MaterialTheme.typography.labelMedium,
                        color = Tidy.Muted,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Spacer(Modifier.height(4.dp))
                PrimaryAction(
                    text = when {
                        chosen == 0 -> "Nothing picked"
                        chosen == 1 -> "Switch off 1 app"
                        else -> "Switch off $chosen apps"
                    },
                    onClick = { vm.runClean() },
                    enabled = chosen > 0 && !state.cleanRunning,
                )
            }
        }
    }
}

@Composable
private fun CleanRow(row: DebloatSuggestion, checked: Boolean, onToggle: () -> Unit) {
    CalmCard(
        onClick = onToggle,
        padding = PaddingValues(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Tidy.Ink,
                    uncheckedColor = Tidy.Faint,
                    checkmarkColor = Tidy.Lime,
                ),
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = Tidy.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = row.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tidy.Muted,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = row.app.pkg,
                    style = MaterialTheme.typography.labelSmall,
                    color = Tidy.Faint,
                    maxLines = 1,
                )
            }
        }
    }
}
