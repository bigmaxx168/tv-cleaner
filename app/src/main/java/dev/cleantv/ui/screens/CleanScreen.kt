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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import dev.cleantv.Screen
import dev.cleantv.tv.DebloatSuggestion
import dev.cleantv.tv.DebloatTarget
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.ChoicePill
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.LauncherPreview
import dev.cleantv.ui.Note
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.TextLink
import dev.cleantv.ui.Tone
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

    // The post-clean offer draws the TV's real apps on its preview shelf.
    LaunchedEffect(state.cleanDone.isNotEmpty()) {
        if (state.cleanDone.isNotEmpty() && state.launchable.isEmpty()) vm.refreshLaunchable()
    }

    val suggestions = dev.cleantv.tv.Debloat.suggestions(state.apps, state.home?.currentHomePkg)
    val defaults = suggestions.filter { it.onByDefault }.map { it.app.pkg }.toSet()
    val picked = state.cleanPicked ?: defaults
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
                    if (defaults.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Note(
                            "The recommended ${if (defaults.size == 1) "app is" else "${defaults.size} apps are"} " +
                                "already ticked. Untick anything you want to keep — the ones that change " +
                                "how the TV works are left off on purpose.",
                            tone = Tone.Good,
                        )
                    } else if (total > 0) {
                        Spacer(Modifier.height(12.dp))
                        Note(
                            "Everything on the recommended list is already switched off on this TV. " +
                                "What is left changes how the TV works, so nothing is ticked for you — " +
                                "pick only what you can do without.",
                            tone = Tone.Neutral,
                        )
                    }
                }
            }

            if (total > 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (defaults.isNotEmpty()) {
                            ChoicePill(
                                text = "Recommended",
                                selected = picked == defaults,
                                onClick = { vm.pickRecommendedClean() },
                            )
                        }
                        ChoicePill(
                            text = "All",
                            selected = picked.size == total,
                            onClick = { vm.pickAllClean() },
                        )
                        ChoicePill(
                            text = "None",
                            selected = picked.isEmpty(),
                            onClick = { vm.pickNoClean() },
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "$chosen of $total",
                            style = MaterialTheme.typography.labelMedium,
                            color = Tidy.Muted,
                        )
                    }
                }
            }

            if (state.cleanDone.isNotEmpty()) {
                item {
                    CalmCard(padding = PaddingValues(18.dp)) {
                        Text(
                            text = "${state.cleanDone.size} ${if (state.cleanDone.size == 1) "app is" else "apps are"} off",
                            style = MaterialTheme.typography.titleSmall,
                            color = Tidy.GreenInk,
                        )
                        Spacer(Modifier.height(14.dp))
                        HomeOffer(state, vm)
                        Spacer(Modifier.height(4.dp))
                        TextLink(
                            text = "Changed your mind? Switch them back on",
                            onClick = { vm.undoClean() },
                            color = Tidy.Muted,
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
                PrimaryAction(
                    text = when {
                        chosen == 0 -> "Nothing picked"
                        picked == defaults && chosen == 1 -> "Switch off the recommended app"
                        picked == defaults -> "Switch off $chosen recommended apps"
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

/**
 * The step after a clean: offer the light home screen, with a picture of what it looks like
 * and a chip for each look. One tap installs it if needed, applies the look, and hands Home
 * over — behind a confirmation, because that is the one change that touches the TV's shell.
 */
@Composable
private fun HomeOffer(state: AppState, vm: CleanTvViewModel) {
    var picked by rememberSaveable { mutableStateOf<String?>(null) }

    Text(
        text = "Next: a calmer home screen",
        style = MaterialTheme.typography.titleMedium,
        color = Tidy.Ink,
    )
    Spacer(Modifier.height(6.dp))
    Body(
        "TV Cleaner Home shows your apps on one shelf instead of rows of recommendations. " +
            "The TV's own launcher stays installed, and this can be undone at any time.",
    )

    val home = state.home
    if (home == null || state.themes.isEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Checking the TV's home screen…",
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
        )
        return
    }

    val pack = state.themes.firstOrNull { it.id == (picked ?: state.activeTheme) } ?: state.themes.first()

    Spacer(Modifier.height(12.dp))
    // One tile per initial, so the shelf reads like four different apps rather than a stutter.
    val shelf = state.launchable
        .map { it.label }
        .distinctBy { it.trim().firstOrNull()?.uppercaseChar() }
    LauncherPreview(pack = pack, labels = shelf)
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.themes.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { theme ->
                    ChoicePill(
                        text = theme.name,
                        selected = theme.id == pack.id,
                        onClick = { picked = theme.id },
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    when {
        !home.installed -> PrimaryAction(
            text = "Install and switch",
            onClick = { vm.askToSetUpHome(pack) },
            icon = Icons.Rounded.Download,
        )
        !home.oursIsHome -> PrimaryAction(
            text = "Make it the home screen",
            onClick = { vm.askToSetUpHome(pack) },
            icon = Icons.Rounded.Home,
        )
        pack.id != state.activeTheme -> PrimaryAction(
            text = "Put this look on the TV",
            onClick = { vm.applyTheme(pack) },
        )
        else -> StatusPill("On the TV now", Tone.Good)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        TextLink(text = "See all the looks", onClick = { vm.open(Screen.Look) })
        TextLink(text = "Compare light launchers", onClick = { vm.open(Screen.Launcher) })
    }
}
