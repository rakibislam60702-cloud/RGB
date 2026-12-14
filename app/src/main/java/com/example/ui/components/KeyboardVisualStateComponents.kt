package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.KeyboardSettings
import com.example.model.LanguageCatalog
import com.example.model.RgbEffect
import com.example.model.TouchTypingEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LegendaryElevatedAllClearButton(
    onAllClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cdAllClear = stringResource(R.string.cd_all_clear)
    val pillShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(30.dp)
            .shadow(
                elevation = 10.dp,
                shape = pillShape,
                ambientColor = Color(0xFF00E5FF),
                spotColor = Color(0xFFF41E9C)
            )
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF1A245C),
                        Color(0xFF2A144D),
                        Color(0xFF0A0F28)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.4.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF00E5FF),
                            Color(0xFF7C3AED),
                            Color(0xFFF41E9C),
                            Color(0xFFF5C84C)
                        )
                    )
                ),
                pillShape
            )
            .semantics { contentDescription = cdAllClear }
            .clickable(onClick = onAllClear)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFFE58F),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.action_all_clear),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KeyboardTopToolbarAndSuggestions(
    suggestions: List<String> = listOf("I'm", "Hello", "Okay", "Good"),
    onBrandClick: () -> Unit = {},
    onEmojiClick: () -> Unit = {},
    onStickerClick: () -> Unit = {},
    onClipboardClick: () -> Unit = {},
    onMicClick: () -> Unit = {},
    onAiClick: () -> Unit = {},
    onSuggestionClick: (String) -> Unit = {},
    onAllClearClick: () -> Unit = {},
    showAllClearButton: Boolean = false,
    isStickerActive: Boolean = false,
    isAiLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF15161B))
            .padding(top = 5.dp, bottom = 4.dp)
    ) {
        // 1. Top Toolbar Row (Rakib official + Multi-Color Legendary Icons: Emoji + Sticker + Clipboard + Mic + AI)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF101736))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFF00E5FF),
                                Color(0xFF7C3AED),
                                Color(0xFFF41E9C),
                                Color(0xFFF5C84C)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(onClick = onBrandClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.brand_header_title),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            val emojiCd = stringResource(R.string.cd_emoji)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics { contentDescription = emojiCd }
                    .clickable(onClick = onEmojiClick),
                contentAlignment = Alignment.Center
            ) {
                ExactEmojiGlyphIcon(modifier = Modifier.size(34.dp))
            }

            val stickerCd = stringResource(R.string.cd_stickers)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics { contentDescription = stickerCd }
                    .clickable(onClick = onStickerClick),
                contentAlignment = Alignment.Center
            ) {
                ExactStickerGlyphIcon(
                    modifier = Modifier
                        .size(34.dp)
                        .then(
                            if (isStickerActive) {
                                Modifier.border(
                                    width = 1.4.dp,
                                    color = Color(0xFFFF5CA8),
                                    shape = RoundedCornerShape(9.5.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onClipboardClick),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x2600E5FF))
                        .border(1.1.dp, Color(0x9900E5FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.cd_clipboard),
                        tint = Color(0xFF26F7FD),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val voiceCd = stringResource(R.string.cd_voice_mic)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .semantics { contentDescription = voiceCd }
                    .clickable(onClick = onMicClick),
                contentAlignment = Alignment.Center
            ) {
                ExactVoiceGlyphIcon(modifier = Modifier.size(34.dp))
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1D2442), Color(0xFF2C1D3E))
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFF5C84C), Color(0xFF00E5FF))
                        ),
                        shape = CircleShape
                    )
                    .clickable(onClick = onAiClick)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFF5C84C),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "AI",
                        color = if (isAiLocked) Color(0xFFF5C84C) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 2. Suggestion Chips Row + Elevated All Clear Button directly above QWERTY
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                suggestions.forEach { word ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSuggestionClick(word) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = Color(0xFFE5E7EB),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (showAllClearButton) {
                LegendaryElevatedAllClearButton(
                    onAllClear = onAllClearClick
                )
            }
        }
    }
}

@Composable
fun StylishNeonKeyTouchBlocked(
    label: String,
    isTouchResponseBlocked: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0C132E),
                        Color(0xFF070C1F)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.25.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF00E5FF),
                            Color(0xFF1D63FF),
                            Color(0xFF7C3AED),
                            Color(0xFFF41E9C)
                        )
                    )
                ),
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (isTouchResponseBlocked) null else androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun GboardGlassKeycap(
    label: String,
    isFunctionKey: Boolean = false,
    isEnterKey: Boolean = false,
    isSpaceKey: Boolean = false,
    allowTouchEffect: Boolean = false,
    cornerRadius: androidx.compose.ui.unit.Dp = 8.dp,
    topRightHint: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null
) {
    val shape = if (isEnterKey) RoundedCornerShape(percent = 44) else RoundedCornerShape(cornerRadius)
    val interactionSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val keyFillBrush = when {
        isEnterKey -> Brush.verticalGradient(
            listOf(Color(0xE63B82F6), Color(0xE61D4ED8))
        )
        isFunctionKey -> Brush.verticalGradient(
            listOf(Color(0x52101522), Color(0x66090D16))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0x47FFFFFF), Color(0x2B1E293B))
        )
    }
    val glassBorderBrush = Brush.verticalGradient(
        listOf(
            Color(0x66FFFFFF),
            Color(0x1FFFFFFF)
        )
    )
    Box(
        modifier = modifier
            .height(46.dp)
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = Color(0x40000000),
                spotColor = Color(0x40000000)
            )
            .clip(shape)
            .background(keyFillBrush)
            .border(BorderStroke(0.95.dp, glassBorderBrush), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = if (allowTouchEffect) androidx.compose.material3.ripple() else null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (topRightHint != null && !isEnterKey && !isFunctionKey && !isSpaceKey) {
            Text(
                text = topRightHint,
                color = Color(0xCCFFFFFF),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        if (content != null) {
            content()
        } else {
            Text(
                text = label,
                color = Color.White,
                fontSize = if (isSpaceKey) 12.sp else 16.sp,
                fontWeight = if (isFunctionKey || isEnterKey) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

enum class GboardReplicaKeyType { LETTER, SHIFT, BACKSPACE, SYMBOL, COMMA_EMOJI, GLOBE, SPACE, PERIOD, ENTER }

data class GboardReplicaKeySpec(
    val label: String,
    val subHint: String? = null,
    val type: GboardReplicaKeyType = GboardReplicaKeyType.LETTER,
    val weight: Float = 1f
)

@Composable
fun FinalGboardReplicaKeyboard(
    modifier: Modifier = Modifier,
    hasPhotoOrBanner: Boolean = false,
    isShifted: Boolean = false,
    isCapsLock: Boolean = false,
    isSearchAction: Boolean = false,
    languageLabel: String = "English",
    onKeyPress: (String) -> Unit = {},
    onBackspace: () -> Unit = {},
    onShift: () -> Unit = {},
    onSymbols: () -> Unit = {},
    onSpace: () -> Unit = {},
    onEnter: () -> Unit = {},
    onGlobe: () -> Unit = {},
    onEmoji: () -> Unit = {}
) {
    var pressedKey by remember { mutableStateOf<GboardReplicaKeySpec?>(null) }

    val row1 = remember {
        listOf(
            GboardReplicaKeySpec("q", "1"), GboardReplicaKeySpec("w", "2"), GboardReplicaKeySpec("e", "3"),
            GboardReplicaKeySpec("r", "4"), GboardReplicaKeySpec("t", "5"), GboardReplicaKeySpec("y", "6"),
            GboardReplicaKeySpec("u", "7"), GboardReplicaKeySpec("i", "8"), GboardReplicaKeySpec("o", "9"),
            GboardReplicaKeySpec("p", "0")
        )
    }
    val row2 = remember {
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { GboardReplicaKeySpec(it) }
    }
    val row3 = remember {
        listOf(
            GboardReplicaKeySpec("", type = GboardReplicaKeyType.SHIFT, weight = 1.38f),
            GboardReplicaKeySpec("z"), GboardReplicaKeySpec("x"), GboardReplicaKeySpec("c"),
            GboardReplicaKeySpec("v"), GboardReplicaKeySpec("b"), GboardReplicaKeySpec("n"),
            GboardReplicaKeySpec("m"),
            GboardReplicaKeySpec("", type = GboardReplicaKeyType.BACKSPACE, weight = 1.38f)
        )
    }
    val row4 = remember(languageLabel) {
        listOf(
            GboardReplicaKeySpec("?123", type = GboardReplicaKeyType.SYMBOL, weight = 1.4f),
            GboardReplicaKeySpec(",", type = GboardReplicaKeyType.COMMA_EMOJI, weight = 0.95f),
            GboardReplicaKeySpec("", type = GboardReplicaKeyType.GLOBE, weight = 0.95f),
            GboardReplicaKeySpec(languageLabel, type = GboardReplicaKeyType.SPACE, weight = 3.6f),
            GboardReplicaKeySpec(".", type = GboardReplicaKeyType.PERIOD, weight = 0.9f),
            GboardReplicaKeySpec("", type = GboardReplicaKeyType.ENTER, weight = 1.45f)
        )
    }

    val containerBg = if (hasPhotoOrBanner) Color.Transparent else Color(0xFF1F2024)
    val letterFill = if (hasPhotoOrBanner) Color(0x4DFFFFFF) else Color(0xFF36373B)
    val funcFill = if (hasPhotoOrBanner) Color(0x66141824) else Color(0xFF2B2C30)
    val keyEdge = if (hasPhotoOrBanner) Color(0x59FFFFFF) else Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerBg)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            row1.forEach { key ->
                GboardReplicaSingleKey(
                    key = key,
                    isShifted = isShifted || isCapsLock,
                    isPressed = pressedKey == key,
                    fill = letterFill,
                    edge = keyEdge,
                    modifier = Modifier.weight(key.weight),
                    onPressedChange = { down -> pressedKey = if (down) key else null },
                    onTap = { onKeyPress(if (isShifted || isCapsLock) key.label.uppercase() else key.label) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 17.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            row2.forEach { key ->
                GboardReplicaSingleKey(
                    key = key,
                    isShifted = isShifted || isCapsLock,
                    isPressed = pressedKey == key,
                    fill = letterFill,
                    edge = keyEdge,
                    modifier = Modifier.weight(key.weight),
                    onPressedChange = { down -> pressedKey = if (down) key else null },
                    onTap = { onKeyPress(if (isShifted || isCapsLock) key.label.uppercase() else key.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            row3.forEach { key ->
                val fill = when {
                    key.type == GboardReplicaKeyType.SHIFT && (isShifted || isCapsLock) -> Color(0xFFA8C7FA)
                    key.type != GboardReplicaKeyType.LETTER -> funcFill
                    else -> letterFill
                }
                GboardReplicaSingleKey(
                    key = key,
                    isShifted = isShifted || isCapsLock,
                    isCapsLock = isCapsLock,
                    isPressed = pressedKey == key,
                    fill = fill,
                    edge = keyEdge,
                    modifier = Modifier.weight(key.weight),
                    onPressedChange = { down -> pressedKey = if (down) key else null },
                    onTap = {
                        when (key.type) {
                            GboardReplicaKeyType.SHIFT -> onShift()
                            GboardReplicaKeyType.BACKSPACE -> onBackspace()
                            else -> onKeyPress(if (isShifted || isCapsLock) key.label.uppercase() else key.label)
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            row4.forEach { key ->
                when (key.type) {
                    GboardReplicaKeyType.ENTER -> {
                        GboardReplicaActionSurface(
                            isSearch = isSearchAction,
                            modifier = Modifier.weight(key.weight),
                            onClick = onEnter
                        )
                    }
                    GboardReplicaKeyType.SPACE -> {
                        GboardReplicaSingleKey(
                            key = key,
                            isShifted = false,
                            isPressed = pressedKey == key,
                            fill = letterFill,
                            edge = keyEdge,
                            modifier = Modifier.weight(key.weight),
                            onPressedChange = { down -> pressedKey = if (down) key else null },
                            onTap = onSpace
                        )
                    }
                    else -> {
                        GboardReplicaSingleKey(
                            key = key,
                            isShifted = false,
                            isPressed = pressedKey == key,
                            fill = funcFill,
                            edge = keyEdge,
                            modifier = Modifier.weight(key.weight),
                            onPressedChange = { down -> pressedKey = if (down) key else null },
                            onTap = {
                                when (key.type) {
                                    GboardReplicaKeyType.SYMBOL -> onSymbols()
                                    GboardReplicaKeyType.COMMA_EMOJI -> onKeyPress(",")
                                    GboardReplicaKeyType.GLOBE -> onGlobe()
                                    GboardReplicaKeyType.PERIOD -> onKeyPress(".")
                                    else -> Unit
                                }
                            },
                            onLongPress = if (key.type == GboardReplicaKeyType.COMMA_EMOJI) onEmoji else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GboardReplicaSingleKey(
    key: GboardReplicaKeySpec,
    isShifted: Boolean,
    isCapsLock: Boolean = false,
    isPressed: Boolean,
    fill: Color,
    edge: Color,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    val keyShape = if (key.type == GboardReplicaKeyType.SYMBOL) CircleShape else RoundedCornerShape(8.dp)
    val displayText = if (key.type == GboardReplicaKeyType.LETTER && isShifted) key.label.uppercase() else key.label
    val showPopupBubble = isPressed && key.type == GboardReplicaKeyType.LETTER

    Box(
        modifier = modifier.height(46.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showPopupBubble) {
            Box(
                modifier = Modifier
                    .offset(y = (-52).dp)
                    .size(width = 42.dp, height = 48.dp)
                    .shadow(4.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF45474D))
                    .zIndex(20f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayText,
                    color = Color.White,
                    fontSize = 23.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(keyShape)
                .background(if (isPressed) Color(0xFF4E5056) else fill)
                .then(
                    if (edge != Color.Transparent) {
                        Modifier.border(0.7.dp, edge, keyShape)
                    } else {
                        Modifier
                    }
                )
                .pointerInput(key) {
                    detectTapGestures(
                        onPress = {
                            onPressedChange(true)
                            tryAwaitRelease()
                            onPressedChange(false)
                        },
                        onTap = { onTap() },
                        onLongPress = { onLongPress?.invoke() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (key.subHint != null) {
                Text(
                    text = key.subHint,
                    color = Color(0xB3FFFFFF),
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp)
                )
            }

            when (key.type) {
                GboardReplicaKeyType.SHIFT -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_shift),
                            tint = if (isShifted) Color(0xFF062E6F) else Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                        if (isCapsLock) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(2.dp)
                                    .background(Color(0xFF062E6F), CircleShape)
                            )
                        }
                    }
                }
                GboardReplicaKeyType.BACKSPACE -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                GboardReplicaKeyType.COMMA_EMOJI -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SentimentSatisfied,
                            contentDescription = stringResource(R.string.cd_emoji),
                            tint = Color(0xCCFFFFFF),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = ",",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.SansSerif,
                            lineHeight = 14.sp,
                            maxLines = 1
                        )
                    }
                }
                GboardReplicaKeyType.GLOBE -> {
                    Image(
                        painter = painterResource(id = R.drawable.ic_neon_globe),
                        contentDescription = stringResource(R.string.cd_switch_ime),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp)
                    )
                }
                GboardReplicaKeyType.SPACE -> {
                    Text(
                        text = displayText,
                        color = Color(0xEBFFFFFF),
                        fontSize = 13.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                GboardReplicaKeyType.SYMBOL -> {
                    Text(
                        text = displayText,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                else -> {
                    Text(
                        text = displayText,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun GboardReplicaActionSurface(
    isSearch: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFA8C7FA), Color(0xFF7CACF8))
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSearch) Icons.Rounded.Search else Icons.AutoMirrored.Rounded.KeyboardReturn,
            contentDescription = stringResource(R.string.cd_enter),
            tint = Color(0xFF062E6F),
            modifier = Modifier.size(22.dp)
        )
    }
}

data class EffectiveKeyboardVisualState(
    val isVipUnlocked: Boolean,
    val isOnlyBlackForced: Boolean,
    val isTouchResponseBlocked: Boolean,
    val allowTouchResponseAnimation: Boolean,
    val isTopToolbarAlwaysVisible: Boolean = true,
    val isAllClearHiddenByDefault: Boolean = true,
    val isSpacebarCursorZoomGlowEnabled: Boolean = true,
    val boardBg: Color,
    val keyBg: Color,
    val keyBorder: Color
) {
    fun toEffectiveSettings(settings: KeyboardSettings): KeyboardSettings {
        return if (allowTouchResponseAnimation) {
            settings
        } else {
            settings.copy(touchEffect = TouchTypingEffect.NONE)
        }
    }
}

fun resolveKeyboardVisualState(
    hasLifetimeVip: Boolean,
    isSevenDayTrialActive: Boolean,
    requestedTouchAnimationEnabled: Boolean
): EffectiveKeyboardVisualState {
    return EffectiveKeyboardVisualState(
        isVipUnlocked = true,
        isOnlyBlackForced = false,
        isTouchResponseBlocked = !requestedTouchAnimationEnabled,
        allowTouchResponseAnimation = requestedTouchAnimationEnabled,
        isTopToolbarAlwaysVisible = true,
        isAllClearHiddenByDefault = true,
        isSpacebarCursorZoomGlowEnabled = true,
        boardBg = Color(0xFF1F2024),
        keyBg = Color(0xFF36373B),
        keyBorder = Color.Transparent
    )
}

data class SmartClipPopupCandidate(
    val key: String,
    val isScreenshot: Boolean,
    val copiedText: String = "",
    val screenshotUri: String = ""
)

fun buildSmartClipPopupCandidate(
    copiedText: String?,
    copiedAtMs: Long,
    screenshotUri: String?,
    screenshotAtMs: Long,
    dismissedKeys: Set<String>
): SmartClipPopupCandidate? {
    val cleanCopy = copiedText?.trim().orEmpty()
    val cleanShot = screenshotUri?.trim().orEmpty()
    val copyKey = cleanCopy.takeIf { it.isNotEmpty() }?.let { "COPY:$it" }?.takeIf { it !in dismissedKeys }
    val shotKey = cleanShot.takeIf { it.isNotEmpty() }?.let { "SHOT:$it" }?.takeIf { it !in dismissedKeys }

    return when {
        copyKey != null && shotKey != null -> {
            if (screenshotAtMs > copiedAtMs) {
                SmartClipPopupCandidate(key = shotKey, isScreenshot = true, screenshotUri = cleanShot)
            } else {
                SmartClipPopupCandidate(key = copyKey, isScreenshot = false, copiedText = cleanCopy)
            }
        }
        copyKey != null -> SmartClipPopupCandidate(key = copyKey, isScreenshot = false, copiedText = cleanCopy)
        shotKey != null -> SmartClipPopupCandidate(key = shotKey, isScreenshot = true, screenshotUri = cleanShot)
        else -> null
    }
}

@Composable
fun FinalSmartClipboardAndScreenshotPopup(
    candidate: SmartClipPopupCandidate?,
    activeLanguageId: String,
    dismissedKeys: Set<String>,
    onDismissPopup: (SmartClipPopupCandidate) -> Unit,
    onPasteText: (String) -> Unit,
    onPasteScreenshot: (String) -> Unit,
    typedTextLength: Int,
    modifier: Modifier = Modifier
) {
    var visibleCandidate by remember { mutableStateOf<SmartClipPopupCandidate?>(null) }
    var lastTextLength by remember { mutableIntStateOf(typedTextLength) }

    LaunchedEffect(candidate, dismissedKeys) {
        visibleCandidate = if (candidate != null && candidate.key !in dismissedKeys) candidate else null
    }

    LaunchedEffect(typedTextLength) {
        if (typedTextLength != lastTextLength) {
            lastTextLength = typedTextLength
            val current = visibleCandidate
            if (current != null) {
                visibleCandidate = null
                onDismissPopup(current)
            }
        }
    }

    val currentPopup = visibleCandidate
    val context = LocalContext.current
    var screenshotThumb by remember(currentPopup?.screenshotUri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(currentPopup?.isScreenshot, currentPopup?.screenshotUri) {
        if (currentPopup?.isScreenshot == true && currentPopup.screenshotUri.isNotEmpty()) {
            screenshotThumb = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(currentPopup.screenshotUri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }.getOrNull()
            }
        } else {
            screenshotThumb = null
        }
    }

    val isBanglaOrBanglish = activeLanguageId == "bn" || activeLanguageId == LanguageCatalog.BANGLISH_ID

    AnimatedVisibility(
        visible = currentPopup != null,
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (currentPopup != null) {
            val isScreenshot = currentPopup.isScreenshot
            Row(
                modifier = Modifier
                    .widthIn(min = 136.dp, max = 278.dp)
                    .height(40.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xEB0F172A), Color(0xEB1B1E2E), Color(0xEB221433))
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFF00E5FF),
                                Color(0xFF7C3AED),
                                Color(0xFFF41E9C),
                                Color(0xFFF5C84C)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        visibleCandidate = null
                        onDismissPopup(currentPopup)
                        if (isScreenshot) {
                            onPasteScreenshot(currentPopup.screenshotUri)
                        } else {
                            onPasteText(currentPopup.copiedText)
                        }
                    }
                    .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                    .testTag(if (isScreenshot) "smart_screenshot_pill_popup" else "smart_clipboard_pill_popup"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isScreenshot) {
                    val thumb = screenshotThumb
                    if (thumb != null && !thumb.isRecycled) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = if (isBanglaOrBanglish) "ছবি" else "Screenshot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(7.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF111318))
                                .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBanglaOrBanglish) "ছ" else "IMG",
                                color = Color(0xFFFFD54F),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isBanglaOrBanglish) "ছবি" else "Screenshot",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF111318)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Paste",
                            tint = Color(0xFF26F7FD),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = currentPopup.copiedText,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .clickable {
                            visibleCandidate = null
                            onDismissPopup(currentPopup)
                        }
                        .testTag("smart_clip_dismiss_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_dismiss_preview),
                        tint = Color(0xFFD5E3F7),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

data class CursorLoupeSnippet(
    val beforeCursor: String,
    val afterCursor: String
) {
    val surroundingText: String get() = beforeCursor + afterCursor
    val cursorIndexInSnippet: Int get() = beforeCursor.length
}

fun buildCursorLoupeSnippet(
    fullText: String,
    cursorPos: Int,
    radiusChars: Int = 7,
    emptyFallback: String = "AI Keyboard"
): CursorLoupeSnippet {
    if (fullText.isEmpty()) {
        return CursorLoupeSnippet(beforeCursor = "", afterCursor = emptyFallback)
    }
    val safePos = cursorPos.coerceIn(0, fullText.length)
    val start = (safePos - radiusChars).coerceAtLeast(0)
    val end = (safePos + radiusChars).coerceAtMost(fullText.length)
    val before = fullText.substring(start, safePos).replace('\n', ' ')
    val after = fullText.substring(safePos, end).replace('\n', ' ')
    if (before.isEmpty() && after.isEmpty()) {
        return CursorLoupeSnippet(beforeCursor = "", afterCursor = emptyFallback)
    }
    return CursorLoupeSnippet(beforeCursor = before, afterCursor = after)
}

@Composable
fun KeyboardTopMagnifyingGlassLoupe(
    visible: Boolean,
    followOffsetDp: Float,
    surroundingText: String,
    cursorIndexInSnippet: Int,
    modifier: Modifier = Modifier
) {
    val safeIdx = cursorIndexInSnippet.coerceIn(0, surroundingText.length)
    val leftText = surroundingText.substring(0, safeIdx)
    val rightText = surroundingText.substring(safeIdx)

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { fullWidth -> -fullWidth },
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 150)),
        exit = slideOutHorizontally(
            targetOffsetX = { fullWidth -> fullWidth },
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .offset(x = followOffsetDp.coerceIn(-48f, 48f).dp)
                .shadow(8.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xF51A202E), Color(0xF525272E), Color(0xF5261D33))
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF00E5FF), Color(0xFFA8C7FA), Color(0xFFF41E9C))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .widthIn(min = 165.dp, max = 265.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(-35f)
                ) {
                    val radius = size.minDimension * 0.30f
                    val center = Offset(size.width * 0.43f, size.height * 0.42f)

                    drawCircle(
                        color = Color(0x3800E5FF),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xFFEAF0FA),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.6f)
                    )
                    drawLine(
                        color = Color(0xFF343740),
                        start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
                        end = Offset(size.width * 0.90f, size.height * 0.88f),
                        strokeWidth = 4.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(leftText)
                    }
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            background = Color(0xBB6D9CF6),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("|")
                    }
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(rightText)
                    }
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SpacebarWithAnimatedLoupe(
    label: String,
    fullText: String,
    cursorPosition: Int,
    onTapSpace: () -> Unit,
    onMoveCursorSteps: (Int) -> Unit,
    onLoupeStateChange: (visible: Boolean, offsetDp: Float, snippet: String, relCursor: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }

    val snippetModel = buildCursorLoupeSnippet(
        fullText = fullText,
        cursorPos = cursorPosition,
        radiusChars = 7,
        emptyFallback = "AI Keyboard"
    )
    val snippet = snippetModel.surroundingText
    val relCursor = snippetModel.cursorIndexInSnippet

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDragging) Color(0xFF484A52) else Color(0xFF36373B))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTapSpace() })
            }
            .pointerInput(fullText.length, snippet, relCursor) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragAccumPx = 0f
                        onLoupeStateChange(true, 0f, snippet, relCursor)
                    },
                    onDragEnd = {
                        isDragging = false
                        dragAccumPx = 0f
                        onLoupeStateChange(false, 0f, snippet, relCursor)
                    },
                    onDragCancel = {
                        isDragging = false
                        dragAccumPx = 0f
                        onLoupeStateChange(false, 0f, snippet, relCursor)
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumPx += dragAmount
                        val offsetDp = (dragAccumPx * 0.20f).coerceIn(-48f, 48f)
                        onLoupeStateChange(true, offsetDp, snippet, relCursor)

                        val stepThreshold = 20f
                        if (dragAccumPx >= stepThreshold) {
                            val steps = (dragAccumPx / stepThreshold).toInt()
                            dragAccumPx -= steps * stepThreshold
                            onMoveCursorSteps(steps)
                        } else if (dragAccumPx <= -stepThreshold) {
                            val steps = (-dragAccumPx / stepThreshold).toInt()
                            dragAccumPx += steps * stepThreshold
                            onMoveCursorSteps(-steps)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xE6FFFFFF),
            fontSize = 13.5.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun CursorTextZoomLoupe(
    beforeCursor: String,
    afterCursor: String,
    modifier: Modifier = Modifier
) {
    KeyboardTopMagnifyingGlassLoupe(
        visible = true,
        followOffsetDp = 0f,
        surroundingText = beforeCursor + afterCursor,
        cursorIndexInSnippet = beforeCursor.length,
        modifier = modifier
    )
}



