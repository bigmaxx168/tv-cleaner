package dev.cleantv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.LauncherOption
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tv

@Composable
fun LauncherScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) { vm.refreshLaunchers() }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Home screen",
            subtitle = "Pick the launcher the TV opens with",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            val current = state.launchers.firstOrNull { it.isCurrent }
            CalmCard {
                Text(
                    text = "Right now",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current?.label ?: "Not reported by the TV",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (current != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = current.component,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Launchers on this TV")
            Spacer(Modifier.height(8.dp))

            if (state.launchers.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Tv,
                    title = if (state.launchersLoading) "Looking…" else "No other launchers found",
                    body = "Install a launcher from the Play Store on the TV first, then come back here.",
                )
            } else {
                state.launchers.forEach { option ->
                    LauncherRow(option) { vm.useLauncher(option) }
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionLabel("Before you switch")
            Spacer(Modifier.height(6.dp))
            Body(
                "Changing the home screen only changes which app opens first. If you also switch off the old " +
                    "launcher, do it after the new one is working — and keep this phone connected so you can undo it.",
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun LauncherRow(option: LauncherOption, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (option.isCurrent) Tidy.LimeSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (option.isCurrent) 1.5.dp else 1.dp,
            if (option.isCurrent) Tidy.LimeInk.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = !option.isCurrent, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = option.pkg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (option.isCurrent) {
                        Tidy.LimeInk.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            if (option.isCurrent) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Tidy.Ink)
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "In use",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, Tidy.LineStrong, RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Use this",
                        style = MaterialTheme.typography.labelMedium,
                        color = Tidy.Ink,
                    )
                }
            }
        }
    }
}
