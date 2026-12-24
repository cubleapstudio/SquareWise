package com.chesscub.app.feature.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceType
import com.chesscub.app.accessibility.rememberReducedMotion

data class CaptureEvent(
    val id: Long,
    val attacker: Piece,
    val victim: Piece,
    val soundStreamId: Int = 0,
) {
    val actionBanner: String
        get() = when (attacker.type) {
            PieceType.ROOK -> "Rook captures ${victim.type.displayName}"
            PieceType.KNIGHT -> "Knight captures ${victim.type.displayName}"
            PieceType.QUEEN -> "Queen captures ${victim.type.displayName}"
            PieceType.BISHOP -> "Bishop captures ${victim.type.displayName}"
            PieceType.PAWN -> "Pawn captures ${victim.type.displayName}"
            PieceType.KING -> "King captures ${victim.type.displayName}"
        }
}

/**
 * Interruptible analytical capture overlay.
 * Tapping anywhere immediately skips to completion.
 */
@Composable
fun CaptureTheatreOverlay(
    event: CaptureEvent,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember(event.id) { Animatable(0f) }
    val reducedMotion = rememberReducedMotion()

    LaunchedEffect(event.id) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = LinearEasing),
            )
        }
        onFinished()
    }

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
                .padding(24.dp),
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

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Review the exchange, then continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
