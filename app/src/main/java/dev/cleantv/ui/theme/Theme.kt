package dev.cleantv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.cleantv.R

/**
 * TV Cleaner's look: a pale lavender page, white cards, one black bar, and two loud accents -
 * lime for the thing to do next, violet for what is kept for later. Colour is used to point,
 * never to decorate: a tinted plate always means "this is a category", a tinted card always
 * means "this one matters more".
 */
object Tidy {
    val Backdrop = Color(0xFFECECF1)
    val Card = Color(0xFFFFFFFF)
    val Raise = Color(0xFFF3F3F8)
    val Ink = Color(0xFF14151A)
    val Muted = Color(0xFF6E7180)
    val Faint = Color(0xFF9A9EAC)

    // Hairlines: a cool grey, never pure black at low opacity (it reads as dirt on white).
    val Line = Color(0xFFE9E9F0)
    val LineStrong = Color(0xFFD8D8E2)

    // The one action colour: black, like the reference's primary button.
    val Blue = Color(0xFF4A6CF7)
    val BlueSoft = Color(0xFFEAF0FF)
    val BlueInk = Color(0xFF3A56D4)

    // Loud accents. Lime carries the next action, violet carries what is kept.
    val Lime = Color(0xFFE2F94D)
    val LimeSoft = Color(0xFFF5FCC9)
    val LimeInk = Color(0xFF3F4A00)
    val Violet = Color(0xFF7B5CFA)
    val VioletSoft = Color(0xFFEFEAFF)
    val VioletInk = Color(0xFF5B3FD6)

    // Semantic colours, toned to sit inside the palette.
    val Green = Color(0xFF1E9E6A)
    val GreenSoft = Color(0xFFE4F7EE)
    val GreenInk = Color(0xFF12734C)
    val Amber = Color(0xFFFFF3D1)
    val AmberInk = Color(0xFF8A5A00)
    val Red = Color(0xFFD93F3F)
    val RedSoft = Color(0xFFFDE8E8)
    val RedInk = Color(0xFFB02A2A)

    // Category hues for small plates and dots only, never for surfaces.
    val Aqua = Color(0xFF0E9AA7)
    val AquaSoft = Color(0xFFE2F6F7)
    val Purple = Violet
    val Orange = Color(0xFFDE8A2E)
    val OrangeSoft = Color(0xFFFFEFDB)
    val Pink = Color(0xFFE0507F)
    val PinkSoft = Color(0xFFFFE9F0)

    // Paper shadow under the sheet and the cards.
    val Shadow = Color(0x14000000)
    val ShadowStrong = Color(0x1F000000)
}

/** Outfit: a geometric sans with real weights, the same file the TV home screen uses. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Outfit = FontFamily(
    Font(R.font.outfit, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.outfit, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.outfit, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.outfit, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.outfit, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

private val typography = Typography(
    displaySmall = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontFamily = Outfit,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)

private val scheme = lightColorScheme(
    primary = Tidy.Ink,
    onPrimary = Color.White,
    primaryContainer = Tidy.Raise,
    onPrimaryContainer = Tidy.Ink,
    secondary = Tidy.Violet,
    onSecondary = Color.White,
    secondaryContainer = Tidy.VioletSoft,
    onSecondaryContainer = Tidy.VioletInk,
    tertiary = Tidy.Blue,
    onTertiary = Color.White,
    background = Tidy.Backdrop,
    onBackground = Tidy.Ink,
    surface = Tidy.Card,
    onSurface = Tidy.Ink,
    surfaceVariant = Tidy.Raise,
    onSurfaceVariant = Tidy.Muted,
    outline = Tidy.LineStrong,
    outlineVariant = Tidy.Line,
    error = Tidy.Red,
    onError = Color.White,
    errorContainer = Tidy.RedSoft,
    onErrorContainer = Tidy.RedInk,
    scrim = Color(0x66000000),
)

/** True when the user turned animations off in system settings: motion collapses to instant changes. */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun CleanTvTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reduce = remember(context) {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    CompositionLocalProvider(LocalReduceMotion provides reduce) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content,
        )
    }
}
