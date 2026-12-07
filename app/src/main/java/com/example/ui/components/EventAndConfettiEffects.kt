package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameEvent
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CelestialStar
import com.example.ui.theme.CoralTitle
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RainbowMagenta
import com.example.ui.theme.VoidViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class TwinkleStar(
    val xFrac: Float,
    val yFrac: Float,
    val baseRadiusDp: Float,
    val phase: Float,
    val speed: Float,
    val isCrossStar: Boolean
)

private data class ConfettiPiece(
    val startXFrac: Float,
    val startYOffset: Float,
    val fallSpeed: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val spinSpeed: Float,
    val color: Color,
    val widthDp: Float,
    val heightDp: Float
)

@Composable
fun EventAtmosphereBackground(
    activeEvent: GameEvent,
    modifier: Modifier = Modifier
) {
    if (activeEvent == GameEvent.NONE) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val stars = remember(activeEvent) {
        val rng = Random(activeEvent.ordinal * 919 + 42)
        List(56) {
            TwinkleStar(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                baseRadiusDp = 1.6f + rng.nextFloat() * 3.2f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 1.2f + rng.nextFloat() * 2.4f,
                isCrossStar = rng.nextFloat() < 0.28f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "event_atmosphere")
    val animClock by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    val gradientColors = when (activeEvent) {
        GameEvent.CELESTIAL -> listOf(
            Color(0xFF170535),
            Color(0xFF3B0F7A),
            Color(0xFF581C87),
            Color(0xFF210744)
        )
        GameEvent.GOLDEN_RUSH -> listOf(
            Color(0xFF2A1802),
            Color(0xFF593506),
            Color(0xFF3E2204)
        )
        GameEvent.RAINBOW_STORM -> listOf(
            Color(0xFF1B103F),
            Color(0xFF4C1D95),
            Color(0xFF0F4C5C)
        )
        GameEvent.VOID_ECLIPSE -> listOf(
            Color(0xFF0B021A),
            Color(0xFF2A0845),
            Color(0xFF120324)
        )
        GameEvent.NONE -> listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
    }

    val particleColor = when (activeEvent) {
        GameEvent.CELESTIAL -> Color.White
        GameEvent.GOLDEN_RUSH -> MoltenGold
        GameEvent.RAINBOW_STORM -> NeonCyan
        GameEvent.VOID_ECLIPSE -> Color(0xFFD8B4FE)
        GameEvent.NONE -> Color.Transparent
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(gradientColors)
        )
        stars.forEachIndexed { index, star ->
            // Smooth appearing & disappearing wave clamped so stars vanish completely and reappear brightly
            val rawWave = sin(animClock * star.speed + star.phase)
            val alpha = ((rawWave + 0.35f) / 1.35f).coerceIn(0f, 1f)
            if (alpha > 0.04f) {
                val cx = star.xFrac * size.width
                val cy = star.yFrac * size.height
                val r = star.baseRadiusDp.dp.toPx() * (0.65f + 0.55f * alpha)
                val starTint = if (activeEvent == GameEvent.RAINBOW_STORM && index % 3 == 0) {
                    RainbowMagenta
                } else {
                    particleColor
                }
                drawCircle(
                    color = starTint.copy(alpha = alpha * 0.25f),
                    radius = r * 2.3f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = starTint.copy(alpha = alpha * 0.95f),
                    radius = r,
                    center = Offset(cx, cy)
                )
                if (star.isCrossStar && alpha > 0.45f) {
                    val arm = r * 3.1f
                    val stroke = (1.4f).dp.toPx()
                    drawLine(
                        color = starTint.copy(alpha = alpha * 0.9f),
                        start = Offset(cx - arm, cy),
                        end = Offset(cx + arm, cy),
                        strokeWidth = stroke
                    )
                    drawLine(
                        color = starTint.copy(alpha = alpha * 0.9f),
                        start = Offset(cx, cy - arm),
                        end = Offset(cx, cy + arm),
                        strokeWidth = stroke
                    )
                }
            }
        }
    }
}

@Composable
fun EventAnnouncementBanner(
    activeEvent: GameEvent,
    timeRemainingSec: Int? = null,
    modifier: Modifier = Modifier
) {
    if (activeEvent == GameEvent.NONE) return
    val bgBrush = when (activeEvent) {
        GameEvent.CELESTIAL -> Brush.horizontalGradient(
            listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFF581C87))
        )
        GameEvent.GOLDEN_RUSH -> Brush.horizontalGradient(
            listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF78350F))
        )
        GameEvent.RAINBOW_STORM -> Brush.horizontalGradient(
            listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFF0284C7))
        )
        GameEvent.VOID_ECLIPSE -> Brush.horizontalGradient(
            listOf(Color(0xFF1E0B36), Color(0xFF5B21B6), Color(0xFF1E0B36))
        )
        GameEvent.NONE -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bgBrush, RoundedCornerShape(14.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("active_event_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (activeEvent == GameEvent.CELESTIAL) Icons.Rounded.AutoAwesome else Icons.Rounded.Bolt,
                contentDescription = activeEvent.title,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = activeEvent.bannerText,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                modifier = Modifier.weight(1f)
            )
            if (timeRemainingSec != null && timeRemainingSec > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = "${timeRemainingSec}s",
                        color = activeEvent.accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LevelCompletedConfettiOverlay(
    completedLevel: Long?,
    bonusSeconds: Int,
    visible: Boolean,
    nextLevel: Long? = null,
    modifier: Modifier = Modifier
) {
    val confettiPieces = remember {
        val rng = Random(2026)
        val palette = listOf(
            MoltenGold,
            EmeraldVictory,
            NeonCyan,
            RainbowMagenta,
            CoralTitle,
            AmethystGlow,
            CelestialStar,
            Color.White
        )
        List(72) {
            ConfettiPiece(
                startXFrac = rng.nextFloat(),
                startYOffset = rng.nextFloat() * 0.45f,
                fallSpeed = 0.65f + rng.nextFloat() * 0.85f,
                driftAmplitude = 18f + rng.nextFloat() * 28f,
                phase = rng.nextFloat() * 6.28f,
                spinSpeed = 120f + rng.nextFloat() * 260f,
                color = palette[it % palette.size],
                widthDp = 6f + rng.nextFloat() * 7f,
                heightDp = 9f + rng.nextFloat() * 10f
            )
        }
    }

    AnimatedVisibility(
        visible = visible && completedLevel != null,
        enter = fadeIn() + scaleIn(initialScale = 0.82f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier.fillMaxSize()
    ) {
        val transition = rememberInfiniteTransition(label = "confetti_fall")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "confetti_progress"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                confettiPieces.forEach { piece ->
                    val yFrac = ((progress * piece.fallSpeed + piece.startYOffset) % 1.15f) - 0.1f
                    val x = (piece.startXFrac * size.width) +
                        cos(progress * 6.28f + piece.phase) * piece.driftAmplitude.dp.toPx()
                    val y = yFrac * size.height
                    val w = piece.widthDp.dp.toPx()
                    val h = piece.heightDp.dp.toPx()
                    rotate(degrees = progress * piece.spinSpeed, pivot = Offset(x, y)) {
                        drawRect(
                            color = piece.color,
                            topLeft = Offset(x - w / 2f, y - h / 2f),
                            size = Size(w, h)
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1038)),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .border(2.dp, MoltenGold, RoundedCornerShape(26.dp))
                    .testTag("level_completed_confetti_popup")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Level Completed",
                        tint = MoltenGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "LEVEL ${completedLevel ?: 1L} COMPLETED!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    if (bonusSeconds > 0) {
                        Surface(
                            color = EmeraldVictory.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.border(1.dp, EmeraldVictory, RoundedCornerShape(99.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = EmeraldVictory,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "+${bonusSeconds}s ADDED TO TIMER!",
                                    color = EmeraldVictory,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    if (nextLevel != null) {
                        Text(
                            text = "Advancing to Level $nextLevel...",
                            color = Color(0xFFE9D5FF),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
