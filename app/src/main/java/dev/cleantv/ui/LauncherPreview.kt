package dev.cleantv.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cleantv.tv.ThemePack
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * A small, honest picture of what TV Cleaner Home looks like on the TV: the look's own
 * wallpaper, the clock, and a shelf of the apps that are actually installed on this TV.
 *
 * It is drawn rather than screenshotted, so it costs a decode of one wallpaper and no
 * round trip to the TV.
 */
@Composable
fun LauncherPreview(
    pack: ThemePack,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val art = remember(pack.wallpaper) { decodeWallpaper(pack.wallpaper) }
    val clock = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(Color(0xFF0A0D13)),
    ) {
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = "${pack.name} wallpaper",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x33000000),
                        0.42f to Color(0x0A000000),
                        1f to Color(0xB8000000),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 12.dp),
        ) {
            Text(
                text = clock,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
            )
            Text(
                text = "Your apps, one shelf",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 10.sp,
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            val shelf = if (labels.isEmpty()) List(4) { "" } else labels.take(4)
            shelf.forEach { label -> ShelfTile(label) }
        }
    }
}

@Composable
private fun ShelfTile(label: String) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(Color(0x2EFFFFFF))
            .border(1.dp, Color(0x3DFFFFFF), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label.trim().take(1).uppercase(),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** A small decode of the wallpaper, so a preview costs a few hundred KB, not 40 MB. */
private fun decodeWallpaper(bytes: ByteArray): ImageBitmap? = runCatching {
    val options = BitmapFactory.Options().apply { inSampleSize = 8 }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}.getOrNull()
