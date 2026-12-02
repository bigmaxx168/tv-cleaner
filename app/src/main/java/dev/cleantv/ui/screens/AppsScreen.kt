package dev.cleantv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cleantv.AppFilter
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.Risk
import dev.cleantv.tv.TvApp
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.ChoicePill
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.apps.isEmpty()) vm.refreshApps()
    }

    val offCount = state.apps.count { !it.enabled }
    val subtitle = when {
        state.apps.isEmpty() -> "Reading the list from the TV"
        offCount == 0 -> "${state.apps.size} apps, all switched on"
        else -> "${state.apps.size} apps, $offCount switched off"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = "Apps", subtitle = subtitle, onBack = { vm.back() })

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = state.appQuery,
                onValueChange = vm::setAppQuery,
                placeholder = { Text("Search by name or package") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.appQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.setAppQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChoicePill(
                    text = "All",
                    selected = state.appFilter == AppFilter.All,
                    onClick = { vm.setAppFilter(AppFilter.All) },
                )
                ChoicePill(
                    text = "Preinstalled",
                    selected = state.appFilter == AppFilter.Preinstalled,
                    onClick = { vm.setAppFilter(AppFilter.Preinstalled) },
                )
                ChoicePill(
                    text = "Off",
                    selected = state.appFilter == AppFilter.Disabled,
                    onClick = { vm.setAppFilter(AppFilter.Disabled) },
                )
                ChoicePill(
                    text = "Mine",
                    selected = state.appFilter == AppFilter.Installed,
                    onClick = { vm.setAppFilter(AppFilter.Installed) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (state.appsLoading && state.apps.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        if (state.visibleApps.isEmpty() && !state.appsLoading) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "Nothing matches",
                body = if (state.apps.isEmpty()) {
                    "The TV did not return any apps. Pull the list again from here in a moment."
                } else {
                    "Try a different word, or tap All to see everything again."
                },
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.visibleApps, key = { it.pkg }) { app ->
                AppRow(
                    app = app,
                    onOpen = { vm.openAppDetail(app) },
                    onToggle = { vm.toggleApp(app) },
                )
            }
        }
    }
}

@Composable
private fun AppRow(app: TvApp, onOpen: () -> Unit, onToggle: () -> Unit) {
    CalmCard(onClick = onOpen, padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!app.enabled) {
                        Spacer(Modifier.width(8.dp))
                        StatusPill("Off", Tone.Neutral)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app.pkg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (app.risk == Risk.CORE) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Keep this one on",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = app.enabled,
                onCheckedChange = { onToggle() },
                enabled = app.risk != Risk.CORE,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
fun riskPill(risk: Risk): Pair<String, Tone> = when (risk) {
    Risk.SAFE -> "Usually safe" to Tone.Good
    Risk.CAUTION -> "Check first" to Tone.Warn
    Risk.CORE -> "Keep this on" to Tone.Bad
}

@Composable
fun RiskBadge(risk: Risk) {
    val (label, tone) = riskPill(risk)
    StatusPill(label, tone)
}

@Composable
fun AppNoteRow(text: String) {
    Body(text)
}
