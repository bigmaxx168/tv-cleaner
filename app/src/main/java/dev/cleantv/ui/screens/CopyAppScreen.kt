package dev.cleantv.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.PhoneApp
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.EmptyState
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy

@Composable
fun CopyAppScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.phoneApps.isEmpty()) vm.loadPhoneApps()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Copy an app",
            subtitle = "Install something from this phone on the TV",
            onBack = { vm.back() },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        ) {
            item {
                CalmCard {
                    Text(
                        text = "Apps on this phone",
                        style = MaterialTheme.typography.titleLarge,
                        color = Tidy.Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Body(
                        "Send an app from this phone to the TV. The TV must accept apps from outside " +
                            "the Play Store for this to work.",
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryAction(
                        text = if (state.phoneAppsLoading) "Reading this phoneâ€¦" else "Refresh the list",
                        icon = Icons.Rounded.Upload,
                        onClick = vm::loadPhoneApps,
                        enabled = !state.phoneAppsLoading,
                    )
                }
                Spacer(Modifier.height(18.dp))
            }

            if (state.phoneAppsLoading && state.phoneApps.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(26.dp).height(26.dp),
                            strokeWidth = 3.dp,
                            color = Tidy.Blue,
                        )
                    }
                }
            }

            if (state.phoneApps.isEmpty() && !state.phoneAppsLoading) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Upload,
                        title = "No apps to copy",
                        body = "Everything installed on this phone came with Android. " +
                            "Install an app on the phone first.",
                    )
                }
            }

            if (state.phoneApps.isNotEmpty()) {
                val mine = state.phoneApps.filter { !it.preinstalled }
                val stock = state.phoneApps.filter { it.preinstalled }

                if (mine.isNotEmpty()) {
                    item {
                        SectionLabel("Apps you installed")
                        Spacer(Modifier.height(8.dp))
                    }
                    items(mine, key = { it.pkg }) { app ->
                        PhoneAppRow(app) { vm.installPhoneApp(app) }
                        Spacer(Modifier.height(10.dp))
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }

                if (stock.isNotEmpty()) {
                    item {
                        SectionLabel("Came with Android on this phone")
                        Spacer(Modifier.height(6.dp))
                        Body(
                            "These came with the phone. Sending one is fine, but most of them do " +
                                "nothing useful on a TV.",
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    items(stock, key = { it.pkg }) { app ->
                        PhoneAppRow(app) { vm.installPhoneApp(app) }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Body(
                        "Some apps will not run on a TV even after they install â€” they expect a touch " +
                            "screen. If one does not open, switch it off again from the Apps screen.",
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneAppRow(app: PhoneApp, onClick: () -> Unit) {
    CalmCard(
        onClick = onClick,
        padding = PaddingValues(horizontal = 18.dp, vertical = 15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = Tidy.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(app.pkg)
                        if (app.bytes > 0) append(" Â· ${size(app.bytes)}")
                        if (app.splits > 0) append(" Â· ${app.splits + 1} files")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tidy.Muted,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, Tidy.LineStrong, RoundedCornerShape(999.dp))
                    .padding(horizontal = 13.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Send",
                    style = MaterialTheme.typography.labelMedium,
                    color = Tidy.Ink,
                )
            }
        }
    }
}

/** A size a person can read at a glance: "48 MB", "1.2 GB". */
private fun size(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format("%.1f GB", mb / 1024) else String.format("%.0f MB", mb)
}
