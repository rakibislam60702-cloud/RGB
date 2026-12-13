package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PremiumStickerItem
import com.example.engine.RgbStickerGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Legendary Sticker icon inside the top keyboard toolbar.
 */
@Composable
fun LegendaryStickerBarIcon(
    isActive: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(11.dp)
    val legendaryBrush = Brush.linearGradient(
        listOf(
            Color(0xFF00E5FF),
            Color(0xFF1D63FF),
            Color(0xFF7C3AED),
            Color(0xFFF41E9C),
            Color(0xFFF5C84C)
        )
    )

    Box(
        modifier = modifier
            .size(34.dp)
            .shadow(
                elevation = if (isActive) 14.dp else 12.dp,
                shape = shape,
                ambientColor = Color(0xFF00E5FF),
                spotColor = Color(0xFFF41E9C)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1B2763), Color(0xFF2E124D), Color(0xFF090E26))
                )
            )
            .border(BorderStroke(if (isActive) 2.dp else 1.6.dp, legendaryBrush), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(21.dp)) {
            val w = size.width
            val h = size.height
            val badge = Path().apply {
                moveTo(w * 0.16f, h * 0.14f)
                lineTo(w * 0.66f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.86f)
                lineTo(w * 0.16f, h * 0.86f)
                close()
            }
            drawPath(
                path = badge,
                brush = Brush.linearGradient(
                    listOf(Color(0xFF00E5FF), Color(0xFF7C3AED), Color(0xFFF41E9C))
                )
            )
            drawPath(
                path = badge,
                color = Color(0xFFFFE58F),
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
            )
            val fold = Path().apply {
                moveTo(w * 0.66f, h * 0.14f)
                lineTo(w * 0.66f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.34f)
                close()
            }
            drawPath(fold, color = Color(0xFFFFE58F))
            val starCx = w * 0.48f
            val starCy = h * 0.54f
            val sr = w * 0.19f
            val star = Path().apply {
                moveTo(starCx, starCy - sr)
                lineTo(starCx + sr * 0.34f, starCy - sr * 0.34f)
                lineTo(starCx + sr, starCy)
                lineTo(starCx + sr * 0.34f, starCy + sr * 0.34f)
                lineTo(starCx, starCy + sr)
                lineTo(starCx - sr * 0.34f, starCy + sr * 0.34f)
                lineTo(starCx - sr, starCy)
                lineTo(starCx - sr * 0.34f, starCy - sr * 0.34f)
                close()
            }
            drawPath(star, color = Color(0xFFFFE58F))
        }
    }
}

/**
 * Dark-neon glass tile displaying one of the 50 character-consistent 3D PNG stickers,
 * with smooth spring press animation and a one-tap Favorite heart toggle.
 */
@Composable
fun Premium3DStickerTile(
    item: PremiumStickerItem,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var thumbBmp by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sticker_tile_scale"
    )
    val accentColor = remember(item.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(item.accentHex)) }
            .getOrDefault(Color(0xFF00E5FF))
    }

    LaunchedEffect(item.id) {
        thumbBmp = withContext(Dispatchers.IO) {
            RgbStickerGenerator.getPremiumStickerThumbnail(context.applicationContext, item)
        }
    }

    val tileShape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(tileShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF151C3B), Color(0xFF0A0E22))
                )
            )
            .border(
                width = if (isFavorite) 1.3.dp else 0.9.dp,
                color = if (isFavorite) Color(0xFFFF4D8D) else accentColor.copy(alpha = 0.42f),
                shape = tileShape
            )
            .pointerInput(item.id) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onSelect() }
                )
            }
            .padding(4.dp)
            .testTag("studio_premium_sticker_${item.id}")
    ) {
        val bmp = thumbBmp
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
            )
        } else {
            Text(
                text = item.title,
                color = accentColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xCC070A16))
                .border(
                    0.8.dp,
                    if (isFavorite) Color(0xFFFF4D8D) else Color.White.copy(alpha = 0.25f),
                    CircleShape
                )
                .clickable(onClick = onToggleFavorite)
                .testTag("studio_sticker_fav_${item.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                tint = if (isFavorite) Color(0xFFFF4D8D) else Color(0xFFB8C4E0),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
