package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ArrowDirection
import com.example.model.ArrowMazeBoard
import com.example.model.ArrowRarity
import com.example.model.GridCell
import com.example.model.MazeArrow
import com.example.model.SkinCatalog
import com.example.ui.theme.CrispInk
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.SlidePurple
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.launch

private class ActiveSlitherArrow(
    val arrow: MazeArrow,
    val progress: Animatable<Float, AnimationVector1D> = Animatable(0f)
)

@Composable
fun ArrowMazeBoardView(
    board: ArrowMazeBoard,
    skinId: String,
    slidingArrow: MazeArrow?,
    blockedArrowId: Int?,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    onArrowTapOrSwipe: (MazeArrow) -> Unit
) {
    val skin = remember(skinId) { SkinCatalog.findById(skinId) }
    val isLightBg = MaterialTheme.colorScheme.background.red > 0.5f
    val defaultInk = if (skinId == "classic_neon") {
        if (isLightBg) CrispInk else Color(0xFFF3F6FF)
    } else {
        skin.primaryColor
    }

    val infiniteTransition = rememberInfiniteTransition(label = "board_fx")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "hint_alpha"
    )
    val rareShimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "rare_shimmer"
    )

    val animScope = rememberCoroutineScope()
    val activeFlyers = remember { mutableStateListOf<ActiveSlitherArrow>() }

    LaunchedEffect(slidingArrow?.id) {
        val item = slidingArrow ?: return@LaunchedEffect
        if (activeFlyers.any { it.arrow.id == item.id }) return@LaunchedEffect
        val flyer = ActiveSlitherArrow(item)
        activeFlyers.add(flyer)
        animScope.launch {
            flyer.progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 320,
                    easing = CubicBezierEasing(0.18f, 0.9f, 0.32f, 1f)
                )
            )
            activeFlyers.remove(flyer)
        }
    }

    val blockedAnim = remember { Animatable(0f) }
    LaunchedEffect(blockedArrowId) {
        if (blockedArrowId != null) {
            blockedAnim.snapTo(0f)
            blockedAnim.animateTo(1f, tween(280))
        }
    }

    val inputMod = if (interactive) {
        Modifier
            .pointerInput(board.arrows, board.gridSize) {
                detectTapGestures { offset ->
                    val hit = findNearestArrow(offset, size.width.toFloat(), size.height.toFloat(), board)
                    if (hit != null) onArrowTapOrSwipe(hit)
                }
            }
            .pointerInput(board.arrows, board.gridSize) {
                var triggered = false
                detectDragGestures(
                    onDragStart = { startOffset ->
                        triggered = false
                        val hit = findNearestArrow(startOffset, size.width.toFloat(), size.height.toFloat(), board)
                        if (hit != null) {
                            triggered = true
                            onArrowTapOrSwipe(hit)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (!triggered) {
                            val hit = findNearestArrow(change.position, size.width.toFloat(), size.height.toFloat(), board)
                            if (hit != null) {
                                triggered = true
                                onArrowTapOrSwipe(hit)
                            }
                        }
                    }
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clipToBounds()
            .padding(6.dp)
            .then(inputMod)
            .testTag("arrow_maze_board")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = board.gridSize.coerceAtLeast(2)
            val pad = 12.dp.toPx()
            val boardW = size.width - pad * 2
            val boardH = size.height - pad * 2
            val cellSize = min(boardW, boardH) / n

            fun cellCenter(cell: GridCell): Offset = Offset(
                x = pad + (cell.col + 0.5f) * cellSize,
                y = pad + (cell.row + 0.5f) * cellSize
            )

            // Draw remaining static / hinted / blocked arrows
            val flyingIds = activeFlyers.map { it.arrow.id }.toSet()
            board.arrows.forEach { arrow ->
                if (flyingIds.contains(arrow.id)) return@forEach
                val isHinted = board.hintedArrowId == arrow.id
                val isBlocked = blockedArrowId == arrow.id

                val pts = arrow.cells.map(::cellCenter)
                val finalPts = if (isBlocked) {
                    // Cool forward lunge toward blocker + recoil shake
                    val t = blockedAnim.value
                    val lunge = sin(t * PI).toFloat() * cellSize * 0.28f
                    val jitter = sin(t * PI * 4).toFloat() * 3.dp.toPx() * (1f - t)
                    val dirShift = dirVector(arrow.exitDirection) * lunge + Offset(jitter, 0f)
                    pts.map { it + dirShift }
                } else pts

                val strokeColor = when {
                    isBlocked -> DemonCrimson
                    isHinted -> SlidePurple.copy(alpha = hintPulse)
                    arrow.rarity != ArrowRarity.STANDARD -> arrow.rarity.primaryColor
                    else -> defaultInk
                }
                val glowColor = when {
                    isBlocked -> DemonCrimson
                    isHinted -> SlidePurple
                    arrow.rarity != ArrowRarity.STANDARD -> arrow.rarity.secondaryColor
                    else -> null
                }

                drawCoolPolylineArrow(
                    points = finalPts,
                    headAngleRad = dirAngleRad(arrow.exitDirection),
                    cellSize = cellSize,
                    strokeColor = strokeColor,
                    glowColor = glowColor,
                    isHighlighted = isHinted || arrow.rarity != ArrowRarity.STANDARD,
                    shimmerPhase = rareShimmer
                )

                // Impact shockwave ring on blocked tap
                if (isBlocked) {
                    val impactCenter = finalPts.last() + dirVector(arrow.exitDirection) * (cellSize * 0.35f)
                    val ringRadius = cellSize * (0.25f + blockedAnim.value * 0.55f)
                    drawCircle(
                        color = DemonCrimson.copy(alpha = (1f - blockedAnim.value) * 0.7f),
                        radius = ringRadius,
                        center = impactCenter,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }

            // Cool Rail-Slither exit animations (supports rapid multi-taps simultaneously)!
            // Bent arrows (-|) physically feed around their corners into the straight exit ray (|)!
            activeFlyers.forEach { flyer ->
                val flying = flyer.arrow
                if (flying.cells.size < 2) return@forEach
                val basePts = flying.cells.map(::cellCenter)
                val unit = dirVector(flying.exitDirection)
                val exitEnd = basePts.last() + unit * (cellSize * (n + 2.5f))
                val rail = basePts + exitEnd

                val cumLen = FloatArray(rail.size)
                for (i in 1 until rail.size) {
                    cumLen[i] = cumLen[i - 1] + dist(rail[i - 1], rail[i])
                }
                val bodyLen = cumLen[basePts.lastIndex]
                val maxTravel = bodyLen + cellSize * (n + 1.2f)
                val p = flyer.progress.value

                val tailDist = p * maxTravel
                val headDist = tailDist + bodyLen

                val activePts = slicePolyline(rail, cumLen, tailDist, headDist)
                val trailStart = (tailDist - cellSize * 1.9f).coerceAtLeast(0f)
                val trailPts = slicePolyline(rail, cumLen, trailStart, tailDist)

                val animColor = if (flying.rarity == ArrowRarity.STANDARD) SlidePurple else flying.rarity.primaryColor
                val trailColor = if (flying.rarity == ArrowRarity.STANDARD) SlidePurple.copy(alpha = 0.32f * (1f - p)) else flying.rarity.secondaryColor.copy(alpha = 0.42f * (1f - p))

                // Speed ribbon behind slithering arrow
                if (trailPts.size >= 2) {
                    val cornerRad = (cellSize * 0.26f).coerceIn(3.dp.toPx(), 12.dp.toPx())
                    val trailPath = buildPath(trailPts)
                    drawPath(
                        path = trailPath,
                        color = trailColor,
                        style = Stroke(
                            width = (cellSize * 0.12f).coerceIn(2.dp.toPx(), 5.dp.toPx()),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.cornerPathEffect(cornerRad)
                        )
                    )
                }

                // Draw slithering arrow body + oriented arrowhead
                if (activePts.size >= 2) {
                    val lastSegAngle = atan2(
                        (activePts.last().y - activePts[activePts.lastIndex - 1].y).toDouble(),
                        (activePts.last().x - activePts[activePts.lastIndex - 1].x).toDouble()
                    ).toFloat()

                    drawCoolPolylineArrow(
                        points = activePts,
                        headAngleRad = lastSegAngle,
                        cellSize = cellSize,
                        strokeColor = animColor.copy(alpha = (1f - (p - 0.72f).coerceAtLeast(0f) / 0.28f).coerceIn(0f, 1f)),
                        glowColor = animColor,
                        isHighlighted = true,
                        shimmerPhase = p
                    )

                    // Kinetic burst sparks around moving head
                    val head = activePts.last()
                    val sparkAlpha = (1f - p).coerceIn(0f, 1f) * 0.85f
                    for (s in -1..1) {
                        val spreadAngle = lastSegAngle + PI.toFloat() + s * 0.55f
                        val sparkOffset = Offset(
                            cos(spreadAngle) * cellSize * (0.35f + p * 0.65f),
                            sin(spreadAngle) * cellSize * (0.35f + p * 0.65f)
                        )
                        drawCircle(
                            color = animColor.copy(alpha = sparkAlpha),
                            radius = (cellSize * 0.08f).coerceIn(1.5.dp.toPx(), 4.dp.toPx()),
                            center = head + sparkOffset
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCoolPolylineArrow(
    points: List<Offset>,
    headAngleRad: Float,
    cellSize: Float,
    strokeColor: Color,
    glowColor: Color?,
    isHighlighted: Boolean,
    shimmerPhase: Float
) {
    if (points.size < 2) return
    val strokeW = (cellSize * 0.145f).coerceIn(2.4.dp.toPx(), 6.dp.toPx())
    val cornerRadius = (cellSize * 0.25f).coerceIn(3.dp.toPx(), 14.dp.toPx())
    val path = buildPath(points)

    // Soft outer glow for rare, hinted, or animated arrows
    if (glowColor != null || isHighlighted) {
        val alpha = 0.20f + 0.12f * sin(shimmerPhase * 2f * PI).toFloat()
        drawPath(
            path = path,
            color = (glowColor ?: strokeColor).copy(alpha = alpha.coerceIn(0.12f, 0.42f)),
            style = Stroke(
                width = strokeW * 2.5f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.cornerPathEffect(cornerRadius)
            )
        )
    }

    // Main arrow stem with smooth rounded corners
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.cornerPathEffect(cornerRadius)
        )
    )

    // Subtle crisp inner highlight on rare/active arrows
    if (isHighlighted) {
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.35f),
            style = Stroke(
                width = strokeW * 0.32f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.cornerPathEffect(cornerRadius)
            )
        )
    }

    // Crisp directional chevron/triangle arrowhead aligned to headAngleRad
    val unit = Offset(cos(headAngleRad), sin(headAngleRad))
    val perp = Offset(-unit.y, unit.x)
    val headLen = (cellSize * 0.28f).coerceIn(6.dp.toPx(), 14.dp.toPx())
    val headHalfWidth = headLen * 0.56f
    val tip = points.last() + unit * (headLen * 0.48f)
    val base = tip - unit * headLen

    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base.x + perp.x * headHalfWidth, base.y + perp.y * headHalfWidth)
        lineTo(base.x - perp.x * headHalfWidth, base.y - perp.y * headHalfWidth)
        close()
    }
    drawPath(path = headPath, color = strokeColor)
}

private fun buildPath(points: List<Offset>): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        lineTo(points[i].x, points[i].y)
    }
}

private fun slicePolyline(
    rail: List<Offset>,
    cumLen: FloatArray,
    startDist: Float,
    endDist: Float
): List<Offset> {
    if (rail.size < 2 || endDist <= startDist) return emptyList()
    val totalLen = cumLen.last()
    val s = startDist.coerceIn(0f, totalLen)
    val e = endDist.coerceIn(0f, totalLen)
    if (e - s <= 0.5f) return emptyList()

    val out = ArrayList<Offset>(rail.size + 2)
    out.add(pointAtArcDist(rail, cumLen, s))
    for (i in 1 until rail.size - 1) {
        val d = cumLen[i]
        if (d > s && d < e) {
            out.add(rail[i])
        }
    }
    out.add(pointAtArcDist(rail, cumLen, e))
    return out
}

private fun pointAtArcDist(rail: List<Offset>, cumLen: FloatArray, d: Float): Offset {
    if (d <= 0f) return rail.first()
    if (d >= cumLen.last()) return rail.last()
    for (i in 1 until rail.size) {
        if (d <= cumLen[i]) {
            val segLen = (cumLen[i] - cumLen[i - 1]).coerceAtLeast(0.0001f)
            val t = ((d - cumLen[i - 1]) / segLen).coerceIn(0f, 1f)
            return Offset(
                x = rail[i - 1].x + (rail[i].x - rail[i - 1].x) * t,
                y = rail[i - 1].y + (rail[i].y - rail[i - 1].y) * t
            )
        }
    }
    return rail.last()
}

private fun dirVector(dir: ArrowDirection): Offset = when (dir) {
    ArrowDirection.UP -> Offset(0f, -1f)
    ArrowDirection.DOWN -> Offset(0f, 1f)
    ArrowDirection.LEFT -> Offset(-1f, 0f)
    ArrowDirection.RIGHT -> Offset(1f, 0f)
}

private fun dirAngleRad(dir: ArrowDirection): Float = when (dir) {
    ArrowDirection.RIGHT -> 0f
    ArrowDirection.DOWN -> (PI / 2.0).toFloat()
    ArrowDirection.LEFT -> PI.toFloat()
    ArrowDirection.UP -> (-PI / 2.0).toFloat()
}

private fun dist(a: Offset, b: Offset): Float =
    hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat()

private fun findNearestArrow(
    tap: Offset,
    width: Float,
    height: Float,
    board: ArrowMazeBoard
): MazeArrow? {
    val n = board.gridSize.coerceAtLeast(2)
    val pad = width * 0.04f
    val cellSize = min(width - pad * 2, height - pad * 2) / n
    val maxDist = cellSize * 0.85f

    var bestArrow: MazeArrow? = null
    var bestDist = Float.MAX_VALUE

    board.arrows.forEach { arrow ->
        for (i in 0 until arrow.cells.size) {
            val c = arrow.cells[i]
            val p1 = Offset(pad + (c.col + 0.5f) * cellSize, pad + (c.row + 0.5f) * cellSize)
            val d = if (i + 1 < arrow.cells.size) {
                val c2 = arrow.cells[i + 1]
                val p2 = Offset(pad + (c2.col + 0.5f) * cellSize, pad + (c2.row + 0.5f) * cellSize)
                pointToSegmentDist(tap, p1, p2)
            } else {
                hypot((tap.x - p1.x).toDouble(), (tap.y - p1.y).toDouble()).toFloat()
            }
            if (d < bestDist && d <= maxDist) {
                bestDist = d
                bestArrow = arrow
            }
        }
    }
    return bestArrow
}

private fun pointToSegmentDist(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return hypot((p.x - a.x).toDouble(), (p.y - a.y).toDouble()).toFloat()
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot((p.x - projX).toDouble(), (p.y - projY).toDouble()).toFloat()
}
