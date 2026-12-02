package dev.cleantv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.ChoicePill
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.theme.Tidy

private data class DnsPreset(val label: String, val host: String)

private val presets = listOf(
    DnsPreset("Cloudflare Family", "family.cloudflare-dns.com"),
    DnsPreset("AdGuard Family", "family.adguard-dns.com"),
    DnsPreset("Quad9", "dns.quad9.net"),
    DnsPreset("CleanBrowsing", "family-filter-dns.cleanbrowsing.org"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DnsScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        if (state.dns == null) vm.refreshDns()
    }

    var mode by rememberSaveable(state.dns?.mode) { mutableStateOf(state.dns?.mode ?: "off") }
    var specifier by rememberSaveable(state.dns?.specifier) {
        mutableStateOf(state.dns?.specifier ?: presets.first().host)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "DNS filter",
            subtitle = "Block ads and trackers before they load",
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
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "On the TV right now",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (state.dns?.mode) {
                                "hostname" -> state.dns.specifier.ifBlank { "Filtering" }
                                "opportunistic" -> "Automatic"
                                null -> "Reading…"
                                else -> "Off"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StatusPill(
                        text = if (state.dns?.isFiltering == true) "Filtering" else "Normal",
                        tone = if (state.dns?.isFiltering == true) Tone.Good else Tone.Neutral,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Mode")
            Spacer(Modifier.height(8.dp))

            ModeRow(
                title = "Off",
                body = "Use whatever DNS the network hands out.",
                selected = mode == "off",
                onClick = { mode = "off" },
            )
            Spacer(Modifier.height(10.dp))
            ModeRow(
                title = "Automatic",
                body = "Use the network's DNS, or an encrypted one if it offers it.",
                selected = mode == "opportunistic",
                onClick = { mode = "opportunistic" },
            )
            Spacer(Modifier.height(10.dp))
            ModeRow(
                title = "Filtering",
                body = "Send lookups to a private DNS service that blocks known ad and tracker domains.",
                selected = mode == "hostname",
                onClick = { mode = "hostname" },
            )

            if (mode == "hostname") {
                Spacer(Modifier.height(16.dp))
                CalmCard {
                    Text(
                        text = "Which service?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presets.forEach { preset ->
                            ChoicePill(
                                text = preset.label,
                                selected = specifier == preset.host,
                                onClick = { specifier = preset.host },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = specifier,
                        onValueChange = { specifier = it.trim() },
                        label = { Text("Private DNS hostname") },
                        placeholder = { Text("dns.nextdns.io/your-id") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Body("NextDNS and similar services give you a personal hostname to paste here.")
                }
            }

            Spacer(Modifier.height(18.dp))
            PrimaryAction(
                text = "Apply on the TV",
                onClick = {
                    vm.applyDns(
                        mode = mode,
                        specifier = if (mode == "hostname") specifier.trim() else "",
                    )
                },
                enabled = mode != "hostname" || specifier.isNotBlank(),
            )

            Spacer(Modifier.height(20.dp))
            SectionLabel("What this does and does not do")
            Spacer(Modifier.height(6.dp))
            Body(
                "This changes the TV's private DNS setting. It filters by domain name, so it removes most " +
                    "in-app ads and trackers, but not ads served from the same domain as the video. " +
                    "Some apps may refuse to load if the filter blocks their lookups — switch back to Off " +
                    "if that happens.",
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ModeRow(title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) Tidy.LimeSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) Tidy.LimeInk.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) Tidy.LimeInk.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Tidy.Ink)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
