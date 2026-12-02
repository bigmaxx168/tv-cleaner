package dev.cleantv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.cleantv.Banner
import dev.cleantv.BannerKind
import dev.cleantv.Busy
import dev.cleantv.ui.theme.Tidy
import kotlinx.coroutines.delay

/** Card radius. White cards on a pale page: soft corners, one hairline, one paper shadow. */
private val CardShape = RoundedCornerShape(18.dp)
private val ButtonShape = RoundedCornerShape(999.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val SheetShape = RoundedCornerShape(26.dp)

enum class Tone { Neutral, Good, Warn, Bad }

/** Soft plate + readable ink, one pair per tone. */
@Composable
fun toneColors(tone: Tone): Pair<Color, Color> = when (tone) {
    Tone.Neutral -> Tidy.Raise to Tidy.Muted
    Tone.Good -> Tidy.GreenSoft to Tidy.GreenInk
    Tone.Warn -> Tidy.Amber to Tidy.AmberInk
    Tone.Bad -> Tidy.RedSoft to Tidy.RedInk
}

/** True when the user turned animations off in system settings. */
@Composable
fun reduceMotion(): Boolean = dev.cleantv.ui.theme.LocalReduceMotion.current

/** The paper shadow every white card wears, so it lifts off the page instead of dissolving into it. */
fun Modifier.cardShadow(radius: Dp = 10.dp, shape: androidx.compose.ui.graphics.Shape = CardShape): Modifier =
    shadow(radius, shape, clip = false, ambientColor = Tidy.Shadow, spotColor = Tidy.ShadowStrong)

/**
 * The frame every screen sits in: the pale page, and one white sheet on top of it.
 * The sheet is what makes the app read as a single calm surface instead of a wall of cards.
 */
@Composable
fun ScreenSheet(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Tidy.Backdrop),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .cardShadow(18.dp, SheetShape)
                .clip(SheetShape)
                .background(Tidy.Card),
        ) {
            content()
        }
    }
}

/** A press that shrinks the surface a hair. Instant when animations are off. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val reduce = reduceMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduce) 0.985f else 1f,
        label = "press",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * The black bar at the top of every screen. It is the app's one piece of chrome: the title on the
 * left, a round back button when there is somewhere to go back to, and the caller's controls on
 * the right, drawn in white whatever colour they ask for.
 */
@Composable
fun TopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(Tidy.Ink)
            .padding(start = if (onBack != null) 10.dp else 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val src = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .pressScale(src)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x1FFFFFFF))
                    .clickable(
                        interactionSource = src,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClickLabel = "Back",
                        onClick = onBack,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0x99FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            trailing()
        }
    }
}

@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(18.dp),
    containerColor: Color = Tidy.Card,
    content: @Composable ColumnScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScale(src) else Modifier)
            .cardShadow(10.dp)
            .clip(CardShape)
            .background(containerColor)
            .border(1.dp, Tidy.Line, CardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = src,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(padding),
        content = content,
    )
}

/** A section heading: bold, dark, sentence case, with room to breathe above it. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = Tidy.Ink,
        modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
    )
}

/** A section heading with a quiet action on its right, like "See all". */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = Tidy.Ink,
            modifier = Modifier.weight(1f),
        )
        if (action != null && onAction != null) {
            TextLink(text = action, onClick = onAction, color = Tidy.Muted)
        }
    }
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = Tidy.Ink,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun Body(text: String, muted: Boolean = true, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (muted) Tidy.Muted else Tidy.Ink,
        modifier = modifier,
    )
}

/** A quiet inline note: a tinted plate, no border, readable ink. */
@Composable
fun Note(text: String, tone: Tone = Tone.Warn, modifier: Modifier = Modifier) {
    val (container, content) = toneColors(tone)
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = content,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

/** The one loud button: black pill, white label. */
@Composable
fun PrimaryAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val src = remember { MutableInteractionSource() }
    val bg = if (enabled) Tidy.Ink else Tidy.Raise
    val fg = if (enabled) Color.White else Tidy.Faint
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(src, enabled)
            .clip(ButtonShape)
            .background(bg)
            .then(if (enabled) Modifier else Modifier.border(1.dp, Tidy.Line, ButtonShape))
            .clickable(
                interactionSource = src,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 54.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, textAlign = TextAlign.Center)
    }
}

/** The quiet button: white pill, hairline, dark label. */
@Composable
fun SecondaryAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(src, enabled)
            .clip(ButtonShape)
            .background(Tidy.Card)
            .border(1.dp, Tidy.LineStrong, ButtonShape)
            .clickable(
                interactionSource = src,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (enabled) Tidy.Ink else Tidy.Faint
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, textAlign = TextAlign.Center)
    }
}

/** A compact pill, for the inside of a coloured card where a full-width button would shout. */@Composable
fun SmallAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
) {
    val src = remember { MutableInteractionSource() }
    val bg = if (dark) Tidy.Ink else Tidy.Card
    val fg = if (dark) Color.White else Tidy.Ink
    Row(
        modifier = modifier
            .pressScale(src)
            .clip(ButtonShape)
            .background(bg)
            .then(if (dark) Modifier else Modifier.border(1.dp, Tidy.LineStrong, ButtonShape))
            .clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

/**
 * A choice in a row of choices: a black pill when picked, a white outline pill when not.
 * Smaller than a button and shorter than a chip, so four of them fit on one line.
 */
@Composable
fun ChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressScale(src)
            .clip(PillShape)
            .background(if (selected) Tidy.Ink else Tidy.Card)
            .then(if (selected) Modifier else Modifier.border(1.dp, Tidy.LineStrong, PillShape))
            .clickable(
                interactionSource = src,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = 38.dp)
            .widthIn(min = 54.dp)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else Tidy.Ink,
            maxLines = 1,
        )
    }
}

/** A bare text action, for the top bar and card footers. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Tidy.BlueInk,
    icon: ImageVector? = null,
) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressScale(src)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
fun StatusPill(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier) {
    val (container, content) = toneColors(tone)
    Surface(modifier = modifier, shape = PillShape, color = container) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        )
    }
}

/** The tiny grey label the reference puts under a card's title: "Beginner · 1 hour". */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(PillShape)
            .background(Tidy.Raise)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Tidy.Muted,
            maxLines = 1,
        )
    }
}

@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Faint,
            modifier = Modifier.width(112.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Tidy.Ink,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A rounded glyph plate: the pastel icon container used everywhere a small mark is needed. */
@Composable
fun GlyphPlate(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Int = 44,
    tint: Color = Tidy.BlueInk,
    plate: Color = Tidy.BlueSoft,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.3f).dp))
            .background(plate),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.5f).dp),
        )
    }
}

/** A thin progress line: ink for progress, grey for the track. */
@Composable
fun ThinBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Tidy.Ink,
    track: Color = Tidy.Raise,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(PillShape)
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(PillShape)
                .background(color),
        )
    }
}

/**
 * A tile in the "do something" grid: pastel mark, bold name, one line of what it does, and an
 * optional badge. The colour is the category, the badge is the state.
 */
@Composable
fun ActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Tidy.BlueInk,
    plate: Color = Tidy.BlueSoft,
    badge: String? = null,
) {
    val src = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(src)
            .cardShadow(8.dp)
            .clip(CardShape)
            .background(Tidy.Card)
            .border(1.dp, Tidy.Line, CardShape)
            .clickable(
                interactionSource = src,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(14.dp),
    ) {
        GlyphPlate(icon = icon, size = 40, tint = tint, plate = plate)
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Tidy.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (badge != null) {
            Spacer(Modifier.height(8.dp))
            Badge(badge)
        }
    }
}

/** One of the small numbers beside the greeting: pastel mark, big value, quiet label. */
@Composable
fun StatChip(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = Tidy.BlueInk,
    plate: Color = Tidy.BlueSoft,
) {
    Column(
        modifier = modifier
            .cardShadow(8.dp)
            .clip(CardShape)
            .background(Tidy.Card)
            .border(1.dp, Tidy.Line, CardShape)
            .padding(horizontal = 10.dp, vertical = 11.dp),
    ) {
        GlyphPlate(icon = icon, size = 30, tint = tint, plate = plate)
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = Tidy.Ink,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Tidy.Muted,
            maxLines = 1,
        )
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlyphPlate(icon = icon, size = 52, tint = Tidy.Faint, plate = Tidy.Raise)
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Tidy.Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = Tidy.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .cardShadow(24.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Tidy.Card)
                .padding(22.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Tidy.Ink)
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted)
            Spacer(Modifier.height(20.dp))
            PrimaryAction(text = confirmLabel, onClick = onConfirm)
            Spacer(Modifier.height(8.dp))
            SecondaryAction(text = dismissLabel, onClick = onDismiss)
        }
    }
}

@Composable
fun BusyOverlay(busy: Busy) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCCECECF1)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(horizontal = 28.dp)
                .cardShadow(24.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Tidy.Card)
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                strokeWidth = 3.dp,
                color = Tidy.Ink,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = busy.title,
                style = MaterialTheme.typography.titleMedium,
                color = Tidy.Ink,
                textAlign = TextAlign.Center,
            )
            if (busy.detail.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = busy.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tidy.Muted,
                    textAlign = TextAlign.Center,
                )
            }
            if (busy.progress != null) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { busy.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(PillShape),
                    color = Tidy.Ink,
                    trackColor = Tidy.Raise,
                )
            }
        }
    }
}

@Composable
fun BannerHost(banner: Banner?, onDismiss: () -> Unit) {
    LaunchedEffect(banner?.id) {
        if (banner != null) {
            delay(4200)
            onDismiss()
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = banner != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            val current = banner ?: return@AnimatedVisibility
            val tone = when (current.kind) {
                BannerKind.Success -> Tone.Good
                BannerKind.Problem -> Tone.Bad
                BannerKind.Info -> Tone.Neutral
            }
            val (_, content) = toneColors(tone)
            val dot = when (tone) {
                Tone.Neutral -> Tidy.Faint
                Tone.Good -> Tidy.Green
                Tone.Warn -> Tidy.Orange
                Tone.Bad -> Tidy.Red
            }
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 26.dp)
                    .fillMaxWidth()
                    .cardShadow(18.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Tidy.Card)
                    .border(1.dp, Tidy.LineStrong, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dot),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = current.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = Tidy.Ink,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.labelLarge,
                    color = Tidy.Muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun TileGrid(
    modifier: Modifier = Modifier,
    spacing: Int = 10,
    tiles: List<@Composable (Modifier) -> Unit>,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
                row.forEach { tile -> tile(Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
