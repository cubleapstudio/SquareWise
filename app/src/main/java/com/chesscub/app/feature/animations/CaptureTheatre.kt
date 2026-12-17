package com.chesscub.app.feature.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesscub.app.feature.board.CharacterPose
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.SunnyGold
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class CaptureEvent(
    val id: Long,
    val attacker: Piece,
    val victim: Piece,
    val soundStreamId: Int = 0,
) {
    val actionBanner: String
        get() = when (attacker.type) {
            PieceType.ROOK -> "STOMP! Elephant flattens ${victim.type.kidName}!"
            PieceType.KNIGHT -> "BOING! Horse leaps on ${victim.type.kidName}!"
            PieceType.QUEEN -> "POOF! Empress zaps ${victim.type.kidName}!"
            PieceType.BISHOP -> "WHIRL! Wizard bubbles ${victim.type.kidName}!"
            PieceType.PAWN -> "BONK! Soldier bumps ${victim.type.kidName}!"
            PieceType.KING -> "ROAR! Lion King tags ${victim.type.kidName}!"
        }
}

/**
 * Interruptible U/A cartoon Capture Theatre overlay.
 * Tapping anywhere immediately skips to completion.
 */
@Composable
fun CaptureTheatreOverlay(
    event: CaptureEvent,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = LinearEasing),
        )
        onFinished()
    }

    val t = progress.value

    // Phase 1: Charge (0..0.38), Phase 2: Impact/Squash (0.38..0.68), Phase 3: Pop-out (0.68..1.0)
    val chargeT = (t / 0.38f).coerceIn(0f, 1f)
    val impactT = ((t - 0.35f) / 0.33f).coerceIn(0f, 1f)
    val exitT = ((t - 0.65f) / 0.35f).coerceIn(0f, 1f)

    val shakeX = if (t in 0.36f..0.55f) (sin(t * 90f) * 10f) else 0f
    val shakeY = if (t in 0.36f..0.55f) (cos(t * 75f) * 8f) else 0f

    val attackerX = when (attackerStyle(event.attacker.type)) {
        AttackerStyle.TRAMPLE -> -110f + 110f * FastOutSlowInEasing.transform(chargeT)
        AttackerStyle.LEAP -> -110f + 110f * chargeT
        else -> -95f + 95f * FastOutSlowInEasing.transform(chargeT)
    }
    val attackerY = when (attackerStyle(event.attacker.type)) {
        AttackerStyle.LEAP -> -sin(chargeT * PI).toFloat() * 95f
        AttackerStyle.TRAMPLE -> -sin(chargeT * PI).toFloat() * 26f
        else -> 0f
    }

    val victimScaleX = when {
        t < 0.38f -> 1f
        t < 0.68f -> 1f + 0.55f * sin(impactT * PI).toFloat()
        else -> (1f - exitT).coerceAtLeast(0f)
    }
    val victimScaleY = when {
        t < 0.38f -> 1f
        t < 0.68f -> (1f - 0.72f * sin(impactT * PI).toFloat()).coerceAtLeast(0.25f)
        else -> (1f - exitT).coerceAtLeast(0f)
    }
    val victimOffsetY = if (t > 0.65f) -exitT * 140f else 0f
    val victimRotation = if (t > 0.65f) exitT * 360f else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .testTag("capture_theatre_overlay")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .offset { IntOffset(shakeX.roundToInt(), shakeY.roundToInt()) },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = event.actionBanner,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier.size(width = 240.dp, height = 150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Dust cloud & cartoon stars burst on impact
                    if (t >= 0.34f) {
                        ImpactParticlesCanvas(
                            impactProgress = ((t - 0.34f) / 0.66f).coerceIn(0f, 1f),
                            accentColor = if (event.attacker.type == PieceType.BISHOP) Color(0xFF7EC8E3) else SunnyGold,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Victim piece (gets playfully flattened / popped with surprised O-eyes)
                    ChessPieceArt(
                        piece = event.victim,
                        pose = if (t >= 0.30f) CharacterPose.SURPRISED else CharacterPose.IDLE,
                        animPhase = impactT,
                        modifier = Modifier
                            .size(80.dp)
                            .offset { IntOffset(40, victimOffsetY.roundToInt()) }
                            .graphicsLayer {
                                scaleX = victimScaleX
                                scaleY = victimScaleY
                                rotationZ = victimRotation
                                alpha = (1f - exitT * 0.8f).coerceIn(0f, 1f)
                            },
                    )

                    // Attacker piece (animates trunk/scepter/shield/staff while charging)
                    ChessPieceArt(
                        piece = event.attacker,
                        pose = CharacterPose.ATTACK,
                        animPhase = sin((t * 2f).coerceIn(0f, 1f) * PI).toFloat(),
                        modifier = Modifier
                            .size(96.dp)
                            .offset { IntOffset(attackerX.roundToInt(), attackerY.roundToInt()) }
                            .scale(if (t in 0.35f..0.55f) 1.14f else 1.0f),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap anywhere to skip",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    modifier = Modifier.alpha(0.8f),
                )
            }
        }
    }
}

private enum class AttackerStyle { TRAMPLE, LEAP, BUMP }

private fun attackerStyle(type: PieceType): AttackerStyle = when (type) {
    PieceType.ROOK -> AttackerStyle.TRAMPLE
    PieceType.KNIGHT -> AttackerStyle.LEAP
    else -> AttackerStyle.BUMP
}

@Composable
private fun ImpactParticlesCanvas(
    impactProgress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.55f, size.height * 0.58f)
        val alpha = (1f - impactProgress).coerceIn(0f, 1f)

        // Shockwave ring
        drawCircle(
            color = accentColor.copy(alpha = alpha * 0.7f),
            radius = 20f + impactProgress * 120f,
            center = center,
            style = Stroke(width = 6f * alpha),
        )

        // Dust puffs & stars radiating outward
        val particleCount = 8
        for (i in 0 until particleCount) {
            val angle = (2.0 * PI * i / particleCount).toFloat()
            val dist = 24f + impactProgress * 115f
            val px = center.x + cos(angle) * dist
            val py = center.y + sin(angle) * dist - impactProgress * 18f

            if (i % 2 == 0) {
                // Cartoon dust cloud puff
                drawCircle(
                    color = Color(0xFFE8DFCE).copy(alpha = alpha * 0.9f),
                    radius = (18f - impactProgress * 8f).coerceAtLeast(4f),
                    center = Offset(px, py),
                )
            } else {
                // Spinning star
                val starSize = (14f - impactProgress * 4f).coerceAtLeast(4f)
                val star = Path().apply {
                    moveTo(px, py - starSize)
                    lineTo(px + starSize * 0.35f, py - starSize * 0.35f)
                    lineTo(px + starSize, py)
                    lineTo(px + starSize * 0.35f, py + starSize * 0.35f)
                    lineTo(px, py + starSize)
                    lineTo(px - starSize * 0.35f, py + starSize * 0.35f)
                    lineTo(px - starSize, py)
                    lineTo(px - starSize * 0.35f, py - starSize * 0.35f)
                    close()
                }
                drawPath(star, accentColor.copy(alpha = alpha))
            }
        }
    }
}
