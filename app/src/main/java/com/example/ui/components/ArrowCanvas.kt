package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectDragGestures
import com.example.model.ArrowDirection
import com.example.model.ArrowRarity
import com.example.model.CustomBadge
import com.example.model.LeaderboardEntry
import com.example.model.PlayerRole
import com.example.model.SkinCatalog
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CelestialStar
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DiamondIce
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RainbowMagenta
import com.example.ui.theme.VoidViolet
import kotlin.math.abs

@Composable
fun SwipeableArrowArena(
    direction: ArrowDirection,
    rarity: ArrowRarity,
    isReversed: Boolean,
    skinId: String,
    progressFraction: Float,
    sensitivity: Float = 1.0f,
    hintText: String,
    modifier: Modifier = Modifier,
    onSwipe: (ArrowDirection) -> Unit
) {
    val skin = remember(skinId) { SkinCatalog.findById(skinId) }
    val primaryColor = if (rarity == ArrowRarity.STANDARD) skin.primaryColor else rarity.primaryColor
    val secondaryColor = if (rarity == ArrowRarity.STANDARD) skin.glowColor else rarity.secondaryColor

    val infiniteTransition = rememberInfiniteTransition(label = "arrow_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val thresholdPx = (48f / sensitivity.coerceIn(0.5f, 2.0f))

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.16f),
                        CosmicSurface.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (isReversed) 2.5.dp else 1.5.dp,
                color = if (isReversed) DemonCrimson else primaryColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(28.dp)
            )
            .pointerInput(direction, rarity, isReversed, thresholdPx) {
                var totalDx = 0f
                var totalDy = 0f
                var dispatched = false
                detectDragGestures(
                    onDragStart = {
                        totalDx = 0f
                        totalDy = 0f
                        dispatched = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (dispatched) return@detectDragGestures
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                        if (abs(totalDx) > thresholdPx || abs(totalDy) > thresholdPx) {
                            dispatched = true
                            val dir = if (abs(totalDx) > abs(totalDy)) {
                                if (totalDx > 0f) ArrowDirection.RIGHT else ArrowDirection.LEFT
                            } else {
                                if (totalDy > 0f) ArrowDirection.DOWN else ArrowDirection.UP
                            }
                            onSwipe(dir)
                        }
                    }
                )
            }
            .testTag("swipe_arena"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension * 0.36f)

            // Outer timer ring
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = radius * 1.18f,
                center = center,
                style = Stroke(width = 8.dp.toPx())
            )
            drawArc(
                color = if (progressFraction < 0.3f) DemonCrimson else primaryColor,
                startAngle = -90f,
                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - radius * 1.18f, center.y - radius * 1.18f),
                size = androidx.compose.ui.geometry.Size(radius * 2.36f, radius * 2.36f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Aura glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = radius * 1.1f * pulse
                ),
                radius = radius * 1.1f * pulse,
                center = center
            )

            val angle = when (direction) {
                ArrowDirection.RIGHT -> 0f
                ArrowDirection.DOWN -> 90f
                ArrowDirection.LEFT -> 180f
                ArrowDirection.UP -> 270f
            }

            rotate(degrees = angle, pivot = center) {
                val r = radius * 0.72f * pulse
                val arrowPath = Path().apply {
                    moveTo(center.x - r * 0.78f, center.y - r * 0.28f)
                    lineTo(center.x + r * 0.05f, center.y - r * 0.28f)
                    lineTo(center.x + r * 0.05f, center.y - r * 0.68f)
                    lineTo(center.x + r * 0.88f, center.y)
                    lineTo(center.x + r * 0.05f, center.y + r * 0.68f)
                    lineTo(center.x + r * 0.05f, center.y + r * 0.28f)
                    lineTo(center.x - r * 0.78f, center.y + r * 0.28f)
                    close()
                }
                drawPath(
                    path = arrowPath,
                    brush = Brush.linearGradient(
                        colors = listOf(primaryColor, secondaryColor),
                        start = Offset(center.x - r, center.y - r),
                        end = Offset(center.x + r, center.y + r)
                    )
                )
                drawPath(
                    path = arrowPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (rarity != ArrowRarity.STANDARD) {
                Surface(
                    color = primaryColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(99.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor)
                ) {
                    Text(
                        text = "${rarity.displayName.uppercase()} • ${rarity.scoreMultiplier}x",
                        color = primaryColor,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            if (isReversed) {
                Surface(
                    color = DemonCrimson,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "REVERSE SWIPE!",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Text(
            text = hintText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
fun RoleBadgePill(role: PlayerRole, modifier: Modifier = Modifier) {
    if (role == PlayerRole.PLAYER) return
    val (bg, fg, label) = when (role) {
        PlayerRole.OWNER -> Triple(MoltenGold, Color(0xFF1F1300), "OWNER")
        PlayerRole.CO_OWNER -> Triple(AmethystGlow, Color(0xFF1A002B), "CO-OWNER")
        PlayerRole.ADMIN -> Triple(NeonCyan, Color(0xFF001C24), "ADMIN")
        PlayerRole.PLAYER -> Triple(Color.Transparent, Color.Transparent, "")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                color = fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CurrencyStrip(profile: LeaderboardEntry, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CurrencyChip("Money", formatCompact(profile.money), EmeraldVictory)
        CurrencyChip("Diamond", formatCompact(profile.diamond), DiamondIce)
        CurrencyChip("Rainbow", formatCompact(profile.rainbow), RainbowMagenta)
        CurrencyChip("Void", formatCompact(profile.voidCrystals), VoidViolet)
        CurrencyChip("Amethyst", formatCompact(profile.amethyst), AmethystGlow)
        CurrencyChip("Celestial", formatCompact(profile.celestial), CelestialStar)
    }
}

@Composable
private fun CurrencyChip(label: String, value: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(text = "$label: $value", style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

@Composable
fun BadgeAvatar(
    badge: CustomBadge,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(badge.imageData) {
        val raw = badge.imageData
        if (raw.isNullOrBlank()) null
        else try {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    val (color, icon) = when {
        badge.iconKey.equals("owner", ignoreCase = true) ||
            badge.name.equals("You are the choosen one", ignoreCase = true) -> MoltenGold to Icons.Rounded.Star
        badge.iconKey.equals("co_owner", ignoreCase = true) ||
            badge.name.equals("Um ok i guess", ignoreCase = true) -> AmethystGlow to Icons.Rounded.WorkspacePremium
        badge.iconKey.equals("admin", ignoreCase = true) ||
            badge.name.equals("Yay admin", ignoreCase = true) -> NeonCyan to Icons.Rounded.Shield
        badge.iconKey.equals("gold", ignoreCase = true) -> MoltenGold to Icons.Rounded.EmojiEvents
        badge.iconKey.equals("diamond", ignoreCase = true) -> DiamondIce to Icons.Rounded.Diamond
        badge.iconKey.equals("rainbow", ignoreCase = true) -> RainbowMagenta to Icons.Rounded.AutoAwesome
        badge.iconKey.equals("void", ignoreCase = true) -> VoidViolet to Icons.Rounded.Bolt
        badge.iconKey.equals("amethyst", ignoreCase = true) -> AmethystGlow to Icons.Rounded.WorkspacePremium
        badge.iconKey.equals("celestial", ignoreCase = true) -> CelestialStar to Icons.Rounded.Star
        else -> NeonCyan to Icons.Rounded.MilitaryTech
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .border(1.5.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = badge.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = badge.name,
                tint = color,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

fun formatCompact(value: Long): String = when {
    value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
    value >= 1_000L -> String.format("%.1fK", value / 1_000.0)
    else -> value.toString()
}
