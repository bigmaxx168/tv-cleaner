package dev.cleantv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.FoundDevice
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.Tone
import dev.cleantv.ui.toneColors
import dev.cleantv.ui.theme.Tidy

@Composable
fun ConnectScreen(state: AppState, vm: CleanTvViewModel) {
    var host by rememberSaveable { mutableStateOf(state.lastHost) }
    var portText by rememberSaveable { mutableStateOf(state.lastPort.toString()) }
    var pairingOpen by rememberSaveable { mutableStateOf(false) }
    var pairingPortText by rememberSaveable { mutableStateOf("") }
    var pairingCode by rememberSaveable { mutableStateOf("") }
    var helpOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Tidy.Lime),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = Tidy.Ink,
                        modifier = Modifier.size(27.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "TV Cleaner",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "A calmer TV, set up from your phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (state.autoConnecting) {
                CalmCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Reconnecting to ${state.lastHost}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Body("This is the TV you used last. Nothing to do unless it stays asleep.")
                        }
                        TextButton(onClick = { vm.cancelAutoConnect() }) {
                            Text("Cancel")
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            if (state.connectError != null) {
                Spacer(Modifier.height(14.dp))
                val (container, content) = toneColors(Tone.Bad)
                CalmCard(containerColor = container) {
                    Text(
                        text = "Could not connect",
                        style = MaterialTheme.typography.titleMedium,
                        color = content,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.connectError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = content,
                    )
                }
            }

            if (!state.autoConnecting && state.lastHost.isNotBlank()) {
                CalmCard {
                    Text(
                        text = "Your TV",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Body("Last used: ${state.lastHost}:${state.lastPort}. The app tries this one by itself when it opens.")
                    Spacer(Modifier.height(14.dp))
                    PrimaryAction(
                        text = "Reconnect",
                        onClick = { vm.connect(state.lastHost, state.lastPort, null, null) },
                        icon = Icons.Rounded.Refresh,
                        enabled = state.connectProgress == null,
                    )
                    TextButton(onClick = vm::forgetLastTv) {
                        Text("Forget this TV")
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            CalmCard {
                Text(
                    text = "First, let the TV accept your phone",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Body("Three small steps on the TV. Nothing changes on it until you decide to.")
                Spacer(Modifier.height(16.dp))
                Step(1, "Open Developer options", "Settings → System → About → tap Build number seven times.")
                Step(2, "Switch on network debugging", "Developer options → Network debugging. Some TVs call it ADB over network.")
                Step(3, "Keep the address visible", "It looks like 192.168.1.24:5555. You will type it below.")
                TextButton(onClick = { helpOpen = !helpOpen }) {
                    Text(if (helpOpen) "Hide the brand notes" else "Different on my TV?")
                }
                if (helpOpen) {
                    Body(
                        "Google TV and Chromecast: Settings → System → About → Android TV OS build, tap it seven times.\n" +
                            "Fire TV: Settings → My Fire TV → About → Fire TV Stick, tap seven times, then Developer Options → ADB debugging.\n" +
                            "Xiaomi and Mi TV: Settings → About → tap the version seven times.\n" +
                            "Sony, Philips, TCL, Hisense: Settings → Device Preferences → About.",
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            CalmCard {
                Text(
                    text = "Find my TV",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Body("Searches your Wi-Fi for TVs that have debugging switched on.")
                Spacer(Modifier.height(14.dp))
                PrimaryAction(
                    text = if (state.scanning) "Searching…" else "Search the network",
                    onClick = vm::scanForTvs,
                    icon = Icons.Rounded.Search,
                    enabled = !state.scanning,
                )
                if (state.foundDevices.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    state.foundDevices.forEach { device ->
                        FoundDeviceRow(device) {
                            host = device.host
                            portText = device.port.toString()
                            vm.connect(device.host, device.port, null, null)
                        }
                    }
                } else if (!state.scanning) {
                    Spacer(Modifier.height(12.dp))
                    Body("Nothing found yet. You can always type the address by hand below.")
                }
            }

            Spacer(Modifier.height(14.dp))

            CalmCard {
                Text(
                    text = "Address of the TV",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("IP address") },
                        placeholder = { Text("192.168.1.24") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { value -> portText = value.filter { it.isDigit() }.take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(96.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                PrimaryAction(
                    text = "Connect",
                    onClick = {
                        vm.connect(
                            host = host,
                            port = portText.toIntOrNull() ?: 5555,
                            pairingPort = null,
                            pairingCode = null,
                        )
                    },
                    enabled = host.isNotBlank(),
                )
            }

            Spacer(Modifier.height(14.dp))

            CalmCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pairingOpen = !pairingOpen },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "The TV shows a pairing code",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(if (pairingOpen) "Open" else "Optional", Tone.Neutral)
                        }
                        Spacer(Modifier.height(3.dp))
                        Body("Newer TVs use a six-digit code instead of a simple Allow prompt.")
                    }
                }
                if (pairingOpen) {
                    Spacer(Modifier.height(14.dp))
                    Body("On the TV open Settings → System → Developer options → Wireless debugging → Pair with a code. It lists a port and a six-digit code.")
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pairingPortText,
                            onValueChange = { value -> pairingPortText = value.filter { it.isDigit() }.take(5) },
                            label = { Text("Pairing port") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = pairingCode,
                            onValueChange = { value -> pairingCode = value.filter { it.isDigit() }.take(6) },
                            label = { Text("Code") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryAction(
                        text = "Pair, then connect",
                        onClick = {
                            vm.connect(
                                host = host,
                                port = portText.toIntOrNull() ?: 5555,
                                pairingPort = pairingPortText.toIntOrNull(),
                                pairingCode = pairingCode,
                            )
                        },
                        enabled = host.isNotBlank() && pairingCode.length >= 6 && pairingPortText.isNotBlank(),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Good to know")
            Spacer(Modifier.height(6.dp))
            Body(
                "Your phone talks to the TV directly over your Wi-Fi. Nothing goes through a server, " +
                    "and the TV asks you to approve this phone the first time.",
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Step(number: Int, title: String, body: String) {
    Row(modifier = Modifier.padding(vertical = 7.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Body(body)
        }
    }
}

@Composable
private fun FoundDeviceRow(device: FoundDevice, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${device.host}:${device.port}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPill(if (device.via == "mDNS") "Wireless" else "Network", Tone.Good)
    }
}
