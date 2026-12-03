package dev.cleantv.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.tv.HomeLauncher
import dev.cleantv.tv.LauncherOption
import dev.cleantv.tv.LightLaunchers
import dev.cleantv.tv.ThemePack
import dev.cleantv.ui.Body
import dev.cleantv.ui.LauncherPreview
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.cardShadow
import dev.cleantv.ui.theme.Tidy

/**
 * The home screen picker: four launchers, each with a picture of what it looks like on the TV.
 *
 * TV Cleaner Home is drawn from the look that is on the TV now; the other three are screenshots
 * of the real launchers, carried in assets. Picking one downloads its APK from GitHub on the
 * phone, installs it on the TV and hands Home over — the TV's own launcher is never uninstalled.
 */
@Composable
fun LauncherScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) {
        vm.refreshLaunchers()
        if (state.home == null || state.themes.isEmpty()) vm.refreshLook(silent = true)
        if (state.launchable.isEmpty()) vm.refreshLaunchable()
    }

    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val currentPkg = state.home?.currentHomePkg
    val selection = picked ?: when (currentPkg) {
        HomeLauncher.PKG -> OWN_ID
        else -> LightLaunchers.all.firstOrNull { it.pkg == currentPkg }?.id
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Home screen",
            subtitle = "Pick what the TV opens with",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Body(
                "A light launcher opens straight to your apps: no sponsored rows, no recommendations " +
                    "and nothing running in the background that you did not open.",
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel("Light launchers")
            Spacer(Modifier.height(8.dp))

            val pack = state.themes.firstOrNull { it.id == state.activeTheme } ?: state.themes.firstOrNull()
            val shelf = state.launchable
                .map { it.label }
                .distinctBy { it.trim().firstOrNull()?.uppercaseChar() }

            LauncherCard(
                name = "TV Cleaner Home",
                meta = "Built in · ${pack?.name ?: "your look"}",
                blurb = "Your apps on one shelf, with the wallpaper and clock of the look you pick. " +
                    "The only launcher here that TV Cleaner can restyle from the phone.",
                note = null,
                selected = selection == OWN_ID,
                isHome = currentPkg == HomeLauncher.PKG,
                installed = state.home?.installed == true,
                onClick = { picked = OWN_ID },
            ) {
                if (pack != null) {
                    LauncherPreview(pack = pack, labels = shelf)
                } else {
                    PreviewPlaceholder("Reading the look from the TV…")
                }
            }

            LightLaunchers.all.forEach { launcher ->
                Spacer(Modifier.height(12.dp))
                LauncherCard(
                    name = launcher.name,
                    meta = "by ${launcher.author} · GPL-3.0 · ${launcher.size}",
                    blurb = launcher.blurb,
                    note = launcher.note,
                    selected = selection == launcher.id,
                    isHome = currentPkg == launcher.pkg,
                    installed = launcher.pkg in state.lightInstalled,
                    onClick = { picked = launcher.id },
                ) {
                    AssetPreview(launcher.preview)
                }
            }

            val others = state.launchers.filter { option ->
                option.pkg != HomeLauncher.PKG && LightLaunchers.all.none { it.pkg == option.pkg }
            }
            if (others.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                SectionLabel("Already on the TV")
                Spacer(Modifier.height(8.dp))
                others.forEach { option ->
                    LauncherRow(option) { vm.useLauncher(option) }
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            Body(
                "Switching the home screen only changes which app opens first. If you also switch off " +
                    "the old launcher, do it after the new one is working — and keep this phone " +
                    "connected so you can undo it.",
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(20.dp))
        }

        LauncherAction(
            state = state,
            selection = selection,
            pack = state.themes.firstOrNull { it.id == state.activeTheme } ?: state.themes.firstOrNull(),
            onOwn = { pack -> vm.askToSetUpHome(pack) },
            onLight = { id -> vm.askForLight(id) },
        )
    }
}

private const val OWN_ID = "cleantv"

/**
 * The one button under the list, worded for what it will actually do: install first, switch an
 * installed launcher, or say that it is already the home screen.
 */
@Composable
private fun LauncherAction(
    state: AppState,
    selection: String?,
    pack: ThemePack?,
    onOwn: (ThemePack) -> Unit,
    onLight: (String) -> Unit,
) {
    val light = LightLaunchers.find(selection.orEmpty())
    val currentPkg = state.home?.currentHomePkg

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        when {
            selection == null -> PrimaryAction(
                text = "Pick a launcher above",
                onClick = {},
                enabled = false,
            )
            selection == OWN_ID -> when {
                currentPkg == HomeLauncher.PKG -> PrimaryAction(
                    text = "On the TV now",
                    onClick = {},
                    enabled = false,
                    icon = Icons.Rounded.Home,
                )
                pack == null -> PrimaryAction(
                    text = "Reading the look from the TV…",
                    onClick = {},
                    enabled = false,
                )
                state.home?.installed == true -> PrimaryAction(
                    text = "Make it the home screen",
                    onClick = { onOwn(pack) },
                    icon = Icons.Rounded.Home,
                )
                else -> PrimaryAction(
                    text = "Install and switch",
                    onClick = { onOwn(pack) },
                    icon = Icons.Rounded.Download,
                )
            }
            light != null -> when {
                currentPkg == light.pkg -> PrimaryAction(
                    text = "On the TV now",
                    onClick = {},
                    enabled = false,
                    icon = Icons.Rounded.Home,
                )
                light.pkg in state.lightInstalled -> PrimaryAction(
                    text = "Switch to ${light.name}",
                    onClick = { onLight(light.id) },
                    icon = Icons.Rounded.Home,
                )
                else -> PrimaryAction(
                    text = "Install ${light.name} and switch",
                    onClick = { onLight(light.id) },
                    icon = Icons.Rounded.Download,
                )
            }
            else -> Unit
        }
    }
}

/**
 * One launcher: its picture, its name, and what it costs. Selected cards get a lime edge and a
 * tick, so the preview that is about to go on the TV is obvious at a glance.
 */
@Composable
private fun LauncherCard(
    name: String,
    meta: String,
    blurb: String,
    note: String?,
    selected: Boolean,
    isHome: Boolean,
    installed: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(if (selected) 16.dp else 8.dp, shape)
            .clip(shape)
            .background(Tidy.Card)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Tidy.LimeInk.copy(alpha = 0.55f) else Tidy.Line,
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        Box {
            preview()
            if (selected && !isHome) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Tidy.Lime),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Picked",
                        tint = Tidy.Ink,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Tidy.Ink,
                    modifier = Modifier.weight(1f),
                )
                when {
                    isHome -> Pill("On the TV now")
                    installed -> Text(
                        text = "Installed",
                        style = MaterialTheme.typography.labelSmall,
                        color = Tidy.GreenInk,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = Tidy.Faint,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = blurb,
                style = MaterialTheme.typography.bodyMedium,
                color = Tidy.Muted,
            )
            if (note != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = Tidy.Faint,
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Tidy.LimeInk,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Tidy.LimeSoft)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** A screenshot of a launcher, carried in assets and decoded once. */
@Composable
private fun AssetPreview(path: String) {
    val context = LocalContext.current
    val bitmap = remember(path) {
        runCatching {
            context.assets.open(path).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()
    }
    PreviewFrame(bitmap, path)
}

@Composable
private fun PreviewPlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(Tidy.Raise),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = Tidy.Faint)
    }
}

@Composable
private fun PreviewFrame(bitmap: ImageBitmap?, description: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color(0xFF0A0D13)),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = description,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            PreviewPlaceholder("No picture")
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
