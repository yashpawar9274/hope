package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.service.CharacterState
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedCharacterView(
    characterState: CharacterState,
    voiceRms: Float = 0f,
    modifier: Modifier = Modifier,
    statusMessage: String = "Myraa is ready",
    onAvatarClick: () -> Unit = {}
) {
    // Infinite animations for ambient breathing and holographic rotation
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_anim")
    
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_scale"
    )

    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hologram_rotation"
    )

    // Sleek dynamic state colors
    val glowColors = when (characterState) {
        CharacterState.IDLE -> listOf(SleekPrimary, SleekSecondary, SleekEmerald)
        CharacterState.LISTENING -> listOf(SleekEmerald, SleekPrimary, Color(0xFF6EE7B7))
        CharacterState.THINKING -> listOf(SleekPrimary, Color(0xFF9A82DB), SleekEmerald)
        CharacterState.TALKING -> listOf(SleekPrimary, Color(0xFFE8DEF8), SleekEmerald)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("animated_character_container"),
        contentAlignment = Alignment.Center
    ) {
        // 1. Ambient Background Particle & Holographic Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(3.dp)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2.2f) * breathingScale

            // Draw glowing concentric energy rings
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColors[0].copy(alpha = 0.25f * auraPulse),
                        glowColors[1].copy(alpha = 0.10f * auraPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.4f
                ),
                center = center,
                radius = radius * 1.4f
            )

            // Orbital holographic runes for THINKING state
            if (characterState == CharacterState.THINKING) {
                for (i in 0 until 12) {
                    val angle = Math.toRadians((rotationAngle + i * 30).toDouble())
                    val orbitX = center.x + (radius * 1.05f) * cos(angle).toFloat()
                    val orbitY = center.y + (radius * 1.05f) * sin(angle).toFloat()
                    drawCircle(
                        color = SleekPrimary.copy(alpha = 0.6f),
                        radius = 3.dp.toPx(),
                        center = Offset(orbitX, orbitY)
                    )
                }
            }

            // Audio wave pulses for TALKING / LISTENING state
            if (characterState == CharacterState.TALKING || characterState == CharacterState.LISTENING) {
                val waveOffset = if (characterState == CharacterState.TALKING) auraPulse * 18.dp.toPx() else voiceRms * 30.dp.toPx()
                drawCircle(
                    color = glowColors[0].copy(alpha = 0.35f),
                    radius = radius + waveOffset,
                    center = center,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = glowColors[1].copy(alpha = 0.20f),
                    radius = radius + waveOffset * 1.5f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 2. Character Visual Frame
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.92f)
                .scale(breathingScale)
                .clip(RoundedCornerShape(28.dp))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glowColors[0].copy(alpha = 0.7f),
                            SleekBorder,
                            glowColors[1].copy(alpha = 0.5f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SleekSurface,
                            SleekSurfaceVariant,
                            SleekBackground
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Animated Crossfade between state visual assets
            Crossfade(
                targetState = characterState,
                animationSpec = tween(350),
                label = "character_state_crossfade"
            ) { state ->
                val drawableRes = when (state) {
                    CharacterState.IDLE -> R.drawable.myraa_idle_1786777499719
                    CharacterState.LISTENING -> R.drawable.myraa_idle_1786777499719
                    CharacterState.THINKING -> R.drawable.myraa_thinking_1786777516997
                    CharacterState.TALKING -> R.drawable.myraa_talking_1786777531153
                }

                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = "Myraa AI Character - ${state.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("myraa_character_image_${state.name.lowercase()}")
                )
            }

            // Bottom Gradient Overlay for subtle text contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, SleekBackground.copy(alpha = 0.85f), SleekBackground)
                        )
                    )
            )

            // Top-Right Live State Badge
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp),
                shape = RoundedCornerShape(12.dp),
                color = SleekSurface.copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(glowColors[0])
                    )
                    Text(
                        text = when (characterState) {
                            CharacterState.IDLE -> "IDLE"
                            CharacterState.LISTENING -> "LISTENING"
                            CharacterState.THINKING -> "THINKING..."
                            CharacterState.TALKING -> "SPEAKING"
                        },
                        color = SleekTextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // Top-Left Name & Identity Tag
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                shape = RoundedCornerShape(12.dp),
                color = SleekSurface.copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Myraa",
                        tint = SleekPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "MYRAA",
                        color = SleekPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // Bottom Floating Emotional Status Indicator
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 14.dp, end = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SleekSurface.copy(alpha = 0.90f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val icon = when (characterState) {
                            CharacterState.IDLE -> Icons.Default.AutoAwesome
                            CharacterState.LISTENING -> Icons.Default.Mic
                            CharacterState.THINKING -> Icons.Default.Psychology
                            CharacterState.TALKING -> Icons.Default.RecordVoiceOver
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = glowColors[0],
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = statusMessage,
                            color = SleekTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

