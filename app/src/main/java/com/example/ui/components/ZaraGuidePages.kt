package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.ImeStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.rememberNeonBorderBrush
import kotlinx.coroutines.launch

private val BlackDeepPurpleBackdrop = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF020105),
        Color(0xFF0B031C),
        Color(0xFF1D0A3E),
        Color(0xFF0D0420),
        Color(0xFF030108)
    )
)

@Composable
internal fun ZaraWelcomeScreen(
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entranceAlpha = remember { Animatable(0f) }
    val entranceScale = remember { Animatable(0.90f) }

    LaunchedEffect(Unit) {
        launch {
            entranceAlpha.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        launch {
            entranceScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "zara_welcome_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "welcome_halo_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "welcome_glow_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BlackDeepPurpleBackdrop)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF5B21B6).copy(alpha = 0.34f * glowAlpha),
                            Color(0xFF00E5FF).copy(alpha = 0.12f * glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.43f),
                        radius = size.minDimension * 0.62f
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("zara_welcome_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .alpha(entranceAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.scale(entranceScale.value)
            ) {
                Box(
                    modifier = Modifier.size(182.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(174.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF7C3AED).copy(alpha = 0.55f * glowAlpha),
                                        NeonCyan.copy(alpha = 0.25f * glowAlpha),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    ForcedNewAppIcon(
                        logoResId = R.drawable.zara_keyboard_logo,
                        size = 126.dp,
                        modifier = Modifier
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = NeonViolet,
                                spotColor = NeonCyan
                            )
                            .border(
                                width = 1.8.dp,
                                brush = rememberNeonBorderBrush(minAlpha = 0.55f, maxAlpha = 0.95f),
                                shape = RoundedCornerShape(30.dp)
                            )
                    )
                }

                Text(
                    text = "Zara Keyboard",
                    fontFamily = OrbitronFamily,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x99160B30))
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(NeonViolet.copy(alpha = 0.72f), NeonCyan.copy(alpha = 0.72f))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "DEVELOPER",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.0.sp,
                        color = NeonCyan.copy(alpha = 0.92f),
                        modifier = Modifier.testTag("welcome_developer_label")
                    )
                    Text(
                        text = "Rakib Official",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE9E2FF),
                        modifier = Modifier.testTag("welcome_rakib_official_badge")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = NeonViolet.copy(alpha = 0.55f),
                            spotColor = NeonCyan.copy(alpha = 0.45f)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF6D28D9),
                                    Color(0xFF2563EB),
                                    Color(0xFF06B6D4)
                                )
                            )
                        )
                        .border(
                            width = 1.3.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFFC4B5FD), NeonCyan)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("onboarding_welcome_next_btn")
                ) {
                    Text(
                        text = "NEXT",
                        fontFamily = OrbitronFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Drawn LAST with high zIndex so the full-screen scrollable Column never blocks SKIP clicks.
        OnboardingTopRightSkipButton(
            onSkip = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(top = 10.dp, end = 14.dp)
        )
    }
}

@Composable
internal fun ZaraCompletionScreen(
    imeStatus: ImeStatus,
    isVoiceSpeaking: Boolean,
    onReplayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember { Animatable(0.65f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { alphaAnim.animateTo(1f, tween(450)) }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "zara_completion_pulse")
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "completion_ring_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BlackDeepPurpleBackdrop)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = 0.22f * ringAlpha),
                            Color(0xFF6D28D9).copy(alpha = 0.24f * ringAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.40f),
                        radius = size.minDimension * 0.65f
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("zara_completion_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(34.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .scale(scaleAnim.value),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        NeonEmerald.copy(alpha = 0.30f * ringAlpha),
                                        NeonViolet.copy(alpha = 0.16f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(NeonEmerald.copy(alpha = ringAlpha), NeonCyan.copy(alpha = ringAlpha))
                                ),
                                shape = CircleShape
                            )
                    )
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Setup complete",
                        tint = NeonEmerald,
                        modifier = Modifier.size(58.dp)
                    )
                }

                Text(
                    text = "You're all set!",
                    fontFamily = OrbitronFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("completion_headline_text")
                )

                Text(
                    text = "এবার আরামে তোমার Zara Keyboard ব্যবহার করো!",
                    fontFamily = NotoSansBengaliFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD8D0FA),
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xA6140A2B))
                        .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GuideStatusCircle(
                        icon = Icons.Filled.Keyboard,
                        label = "IME On",
                        done = imeStatus.isEnabled
                    )
                    GuideStatusCircle(
                        icon = Icons.Filled.TouchApp,
                        label = "IME Active",
                        done = imeStatus.isSelected
                    )
                }

                Text(
                    text = "Zara Keyboard • Rakib Official",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )

                VoiceGuideMiniControlPill(
                    isVoiceSpeaking = isVoiceSpeaking,
                    onReplayVoice = onReplayVoice,
                    onStopVoice = onStopVoice
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = NeonEmerald.copy(alpha = 0.45f),
                            spotColor = NeonCyan.copy(alpha = 0.45f)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF059669),
                                    Color(0xFF0891B2),
                                    Color(0xFF6D28D9)
                                )
                            )
                        )
                        .border(
                            width = 1.3.dp,
                            brush = Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan)),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("onboarding_completion_done_btn")
                ) {
                    Text(
                        text = "Start Using Zara Keyboard",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Start using app",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Drawn LAST with high zIndex so the full-screen scrollable Column never blocks SKIP clicks.
        OnboardingTopRightSkipButton(
            onSkip = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(top = 10.dp, end = 14.dp)
        )
    }
}

@Composable
private fun VoiceGuideMiniControlPill(
    isVoiceSpeaking: Boolean,
    onReplayVoice: () -> Unit,
    onStopVoice: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0x99160A33))
            .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onReplayVoice)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("onboarding_voice_replay_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isVoiceSpeaking) Icons.Filled.VolumeUp else Icons.Filled.Refresh,
                contentDescription = "Replay voice",
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isVoiceSpeaking) "Speaking…" else "Replay Voice",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan
            )
        }

        if (isVoiceSpeaking) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x44F41E9C))
                    .clickable(onClick = onStopVoice)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("onboarding_voice_stop_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop voice",
                    tint = NeonMagenta,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Stop",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonMagenta
                )
            }
        }
    }
}

@Composable
internal fun GuideStatusCircle(
    icon: ImageVector,
    label: String,
    done: Boolean
) {
    val accent = if (done) NeonEmerald else NeonCyan
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFF150A30))
                .border(1.4.dp, accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (done) NeonEmerald else TextPrimary
        )
    }
}
