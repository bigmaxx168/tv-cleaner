package dev.cleantv.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.cleantv.AppState
import dev.cleantv.CleanTvViewModel
import dev.cleantv.Screen
import dev.cleantv.tv.ThemePack
import dev.cleantv.ui.Body
import dev.cleantv.ui.CalmCard
import dev.cleantv.ui.GlyphPlate
import dev.cleantv.ui.Note
import dev.cleantv.ui.PrimaryAction
import dev.cleantv.ui.SecondaryAction
import dev.cleantv.ui.SectionLabel
import dev.cleantv.ui.StatusPill
import dev.cleantv.ui.TextLink
import dev.cleantv.ui.Tone
import dev.cleantv.ui.TopBar
import dev.cleantv.ui.pressScale
import dev.cleantv.ui.theme.Tidy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication

/**
 * The home screen: install TV Cleaner Home, hand Home over to it, and choose its look.
 * Everything here is reversible; the screen says so, and the actions say what they change.
 */
@Composable
fun LookScreen(state: AppState, vm: CleanTvViewModel) {
    LaunchedEffect(Unit) { vm.refreshLook() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.applyPhoto(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = "Home screen",
            subtitle = "A calmer home screen, and how it looks",
            onBack = { vm.back() },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            HomeCard(state, vm)

            Spacer(Modifier.height(22.dp))
            SectionLabel("Look")
            Spacer(Modifier.height(8.dp))
            Body(
                "A look changes the wallpaper, the dock and how the tiles sit. " +
                    "Your apps stay exactly where they are.",
            )
            Spacer(Modifier.height(12.dp))

            if (state.themes.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 3.dp,
                        color = Tidy.Blue,
                    )
                }
            } else if (state.home?.installed != true) {
                Note(
                    "Install TV Cleaner Home above first — the look is written into its own folder on the TV.",
                    tone = Tone.Neutral,
                )
            } else {
                ThemeGrid(
                    themes = state.themes,
                    active = state.activeTheme,
                    onPick = { vm.applyTheme(it) },
                    onPhoto = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
            }

            Spacer(Modifier.height(18.dp))
            Note(
                "TV Cleaner only changes the home screen. Nothing is uninstalled, and the TV's own " +
                    "launcher can be switched back on from here at any time.",
                tone = Tone.Neutral,
            )

            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HomeCard(state: AppState, vm: CleanTvViewModel) {
    val home = state.home
    CalmCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphPlate(icon = Icons.Rounded.Tv, size = 46)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "TV Cleaner Home",
                    style = MaterialTheme.typography.titleLarge,
                    color = Tidy.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        home == null -> "Checking…"
                        !home.installed -> "Not installed yet"
                        home.versionName != null -> "Installed · version ${home.versionName}"
                        else -> "Installed"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tidy.Muted,
                )
            }
            Spacer(Modifier.width(8.dp))
            when {
                home?.oursIsHome == true -> StatusPill("In use", Tone.Good)
                home?.installed == true -> StatusPill("Ready", Tone.Neutral)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Home now: ${homeLabel(state)}",
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
        )

        Spacer(Modifier.height(16.dp))
        when {
            home == null -> Unit
            !home.installed -> PrimaryAction(
                text = "Install TV Cleaner Home",
                onClick = { vm.installHome() },
                icon = Icons.Rounded.Download,
            )
            !home.oursIsHome -> {
                PrimaryAction(
                    text = "Make it the home screen",
                    onClick = { vm.askToHandOver() },
                    icon = Icons.Rounded.Home,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryAction(
                    text = "Remove it from the TV",
                    onClick = { vm.askToUninstallHome() },
                )
            }
            else -> {
                SecondaryAction(
                    text = "Put the TV's own home screen back",
                    onClick = { vm.askToUninstallHome() },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        TextLink(
            text = "Compare launchers",
            onClick = { vm.open(Screen.Launcher) },
            color = Tidy.BlueInk,
        )
    }
}

private fun homeLabel(state: AppState): String {
    val pkg = state.home?.currentHomePkg
    if (pkg == null) return "the TV's own launcher"
    if (pkg == dev.cleantv.tv.HomeLauncher.PKG) return "TV Cleaner Home"
    val known = state.launchers.firstOrNull { it.pkg == pkg }?.label
        ?: state.apps.firstOrNull { it.pkg == pkg }?.label
    return known ?: pkg
}

@Composable
private fun ThemeGrid(
    themes: List<ThemePack>,
    active: String?,
    onPick: (ThemePack) -> Unit,
    onPhoto: (() -> Unit)? = null,
) {
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        themes.forEach { pack ->
            add { modifier ->
                ThemeCard(
                    pack = pack,
                    selected = pack.id == active,
                    onClick = { onPick(pack) },
                    modifier = modifier,
                )
            }
        }
        if (onPhoto != null) {
            add { modifier -> PhotoCard(onClick = onPhoto, modifier = modifier) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tile -> tile(Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** The sixth tile: the user's own picture, drawn with the same frame as the built-in looks. */
@Composable
private fun PhotoCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .pressScale(src)
            .clip(shape)
            .background(Tidy.Card)
            .border(1.dp, Tidy.Line, shape)
            .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(11.dp))
                .background(Tidy.LimeSoft),
            contentAlignment = Alignment.Center,
        ) {
            GlyphPlate(icon = Icons.Rounded.Photo, size = 42, tint = Tidy.LimeInk, plate = Tidy.Lime)
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = "Your photo",
            style = MaterialTheme.typography.titleMedium,
            color = Tidy.Ink,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Pick a picture from this phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ThemeCard(pack: ThemePack, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .pressScale(src)
            .clip(shape)
            .background(Tidy.Card)
            .border(if (selected) 2.dp else 1.dp, if (selected) Tidy.Ink else Tidy.Line, shape)
            .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(11.dp))
                .background(Tidy.Raise),
        ) {
            preview(pack.wallpaper)?.let { bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = "${pack.name} wallpaper",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Tidy.Ink)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "On the TV",
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = pack.name,
            style = MaterialTheme.typography.titleMedium,
            color = Tidy.Ink,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = pack.blurb,
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
    }
}

/** A small decode of the theme wallpaper, so five previews cost a few hundred KB, not 40 MB. */
@Composable
private fun preview(bytes: ByteArray): ImageBitmap? = remember(bytes) {
    runCatching {
        val options = BitmapFactory.Options().apply { inSampleSize = 8 }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }.getOrNull()
}
