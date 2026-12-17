package com.chesscub.app.feature.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.chesscub.app.theme.IvoryPieceFill
import com.chesscub.app.theme.IvoryPieceStroke
import com.chesscub.app.theme.MidnightPieceFill
import com.chesscub.app.theme.MidnightPieceStroke
import com.chesscub.app.theme.SunnyGold
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType

@Composable
fun ChessPieceArt(
    piece: Piece,
    modifier: Modifier = Modifier,
) {
    val fill = if (piece.color == PieceColor.WHITE) IvoryPieceFill else MidnightPieceFill
    val stroke = if (piece.color == PieceColor.WHITE) IvoryPieceStroke else MidnightPieceStroke
    val accent = if (piece.color == PieceColor.WHITE) SunnyGold else Color(0xFF7EC8E3)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.055f).coerceAtLeast(2f)

        // Subtle base shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.18f, h * 0.84f),
            size = Size(w * 0.64f, h * 0.11f),
        )

        when (piece.type) {
            PieceType.PAWN -> drawSoldierPawn(w, h, fill, stroke, accent, strokeWidth)
            PieceType.ROOK -> drawElephantRook(w, h, fill, stroke, accent, strokeWidth)
            PieceType.KNIGHT -> drawHorseKnight(w, h, fill, stroke, accent, strokeWidth)
            PieceType.BISHOP -> drawWizardBishop(w, h, fill, stroke, accent, strokeWidth)
            PieceType.QUEEN -> drawEmpressQueen(w, h, fill, stroke, accent, strokeWidth)
            PieceType.KING -> drawLionKing(w, h, fill, stroke, accent, strokeWidth)
        }
    }
}

private fun DrawScope.drawPedestal(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    strokeWidth: Float,
) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.22f, h * 0.74f),
        size = Size(w * 0.56f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.22f, h * 0.74f),
        size = Size(w * 0.56f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        style = Stroke(width = strokeWidth),
    )
}

private fun DrawScope.drawSoldierPawn(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Body tunic
    val body = Path().apply {
        moveTo(w * 0.32f, h * 0.74f)
        lineTo(w * 0.38f, h * 0.48f)
        lineTo(w * 0.62f, h * 0.48f)
        lineTo(w * 0.68f, h * 0.74f)
        close()
    }
    drawPath(body, fill)
    drawPath(body, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))

    // Friendly round helmet head
    drawCircle(fill, radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.35f))
    drawCircle(stroke, radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.35f), style = Stroke(strokeWidth))

    // Helmet plume
    drawOval(accent, topLeft = Offset(w * 0.44f, h * 0.13f), size = Size(w * 0.12f, h * 0.09f))
    // Cute eyes
    drawCircle(stroke, radius = w * 0.025f, center = Offset(w * 0.45f, h * 0.36f))
    drawCircle(stroke, radius = w * 0.025f, center = Offset(w * 0.55f, h * 0.36f))
}

private fun DrawScope.drawElephantRook(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Castle turret crown on elephant back
    val turret = Path().apply {
        moveTo(w * 0.32f, h * 0.30f)
        lineTo(w * 0.32f, h * 0.16f)
        lineTo(w * 0.40f, h * 0.16f)
        lineTo(w * 0.40f, h * 0.22f)
        lineTo(w * 0.46f, h * 0.22f)
        lineTo(w * 0.46f, h * 0.16f)
        lineTo(w * 0.54f, h * 0.16f)
        lineTo(w * 0.54f, h * 0.22f)
        lineTo(w * 0.60f, h * 0.22f)
        lineTo(w * 0.60f, h * 0.16f)
        lineTo(w * 0.68f, h * 0.16f)
        lineTo(w * 0.68f, h * 0.30f)
        close()
    }
    drawPath(turret, accent)
    drawPath(turret, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))

    // Big elephant ears
    drawOval(fill, topLeft = Offset(w * 0.15f, h * 0.30f), size = Size(w * 0.20f, h * 0.26f))
    drawOval(stroke, topLeft = Offset(w * 0.15f, h * 0.30f), size = Size(w * 0.20f, h * 0.26f), style = Stroke(strokeWidth))
    drawOval(fill, topLeft = Offset(w * 0.65f, h * 0.30f), size = Size(w * 0.20f, h * 0.26f))
    drawOval(stroke, topLeft = Offset(w * 0.65f, h * 0.30f), size = Size(w * 0.20f, h * 0.26f), style = Stroke(strokeWidth))

    // Elephant body & head
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.27f, h * 0.28f),
        size = Size(w * 0.46f, h * 0.47f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.27f, h * 0.28f),
        size = Size(w * 0.46f, h * 0.47f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        style = Stroke(strokeWidth),
    )

    // Playful curved trunk
    val trunk = Path().apply {
        moveTo(w * 0.50f, h * 0.46f)
        cubicTo(w * 0.50f, h * 0.62f, w * 0.66f, h * 0.64f, w * 0.62f, h * 0.53f)
    }
    drawPath(trunk, stroke, style = Stroke(strokeWidth * 1.4f, cap = StrokeCap.Round))

    // Eyes
    drawCircle(stroke, radius = w * 0.028f, center = Offset(w * 0.40f, h * 0.40f))
    drawCircle(stroke, radius = w * 0.028f, center = Offset(w * 0.60f, h * 0.40f))
}

private fun DrawScope.drawHorseKnight(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Flowing mane accent
    val mane = Path().apply {
        moveTo(w * 0.48f, h * 0.18f)
        cubicTo(w * 0.72f, h * 0.26f, w * 0.74f, h * 0.54f, w * 0.66f, h * 0.72f)
        lineTo(w * 0.54f, h * 0.72f)
        close()
    }
    drawPath(mane, accent)
    drawPath(mane, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))

    // Horse head silhouette
    val head = Path().apply {
        moveTo(w * 0.34f, h * 0.74f)
        lineTo(w * 0.36f, h * 0.48f)
        lineTo(w * 0.22f, h * 0.46f)
        lineTo(w * 0.24f, h * 0.34f)
        lineTo(w * 0.38f, h * 0.23f)
        lineTo(w * 0.42f, h * 0.13f) // ear
        lineTo(w * 0.50f, h * 0.21f)
        cubicTo(w * 0.64f, h * 0.28f, w * 0.64f, h * 0.55f, w * 0.62f, h * 0.74f)
        close()
    }
    drawPath(head, fill)
    drawPath(head, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
    drawCircle(stroke, radius = w * 0.028f, center = Offset(w * 0.39f, h * 0.32f))
}

private fun DrawScope.drawWizardBishop(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Cloak body
    val body = Path().apply {
        moveTo(w * 0.30f, h * 0.74f)
        lineTo(w * 0.38f, h * 0.42f)
        lineTo(w * 0.62f, h * 0.42f)
        lineTo(w * 0.70f, h * 0.74f)
        close()
    }
    drawPath(body, fill)
    drawPath(body, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))

    // Pointed wizard hat
    val hat = Path().apply {
        moveTo(w * 0.24f, h * 0.44f)
        lineTo(w * 0.50f, h * 0.13f)
        lineTo(w * 0.76f, h * 0.44f)
        close()
    }
    drawPath(hat, accent)
    drawPath(hat, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
    // Star/gem on hat
    drawCircle(fill, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.32f))
}

private fun DrawScope.drawEmpressQueen(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Gown
    val gown = Path().apply {
        moveTo(w * 0.26f, h * 0.74f)
        lineTo(w * 0.35f, h * 0.40f)
        lineTo(w * 0.65f, h * 0.40f)
        lineTo(w * 0.74f, h * 0.74f)
        close()
    }
    drawPath(gown, fill)
    drawPath(gown, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))

    // 3-point Royal Crown
    val crown = Path().apply {
        moveTo(w * 0.28f, h * 0.40f)
        lineTo(w * 0.24f, h * 0.20f)
        lineTo(w * 0.40f, h * 0.30f)
        lineTo(w * 0.50f, h * 0.15f)
        lineTo(w * 0.60f, h * 0.30f)
        lineTo(w * 0.76f, h * 0.20f)
        lineTo(w * 0.72f, h * 0.40f)
        close()
    }
    drawPath(crown, accent)
    drawPath(crown, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
    drawCircle(fill, radius = w * 0.032f, center = Offset(w * 0.24f, h * 0.19f))
    drawCircle(fill, radius = w * 0.036f, center = Offset(w * 0.50f, h * 0.14f))
    drawCircle(fill, radius = w * 0.032f, center = Offset(w * 0.76f, h * 0.19f))
}

private fun DrawScope.drawLionKing(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    strokeWidth: Float,
) {
    drawPedestal(w, h, fill, stroke, strokeWidth)
    // Fluffy lion mane
    drawCircle(accent, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.50f))
    drawCircle(stroke, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(strokeWidth))

    // Lion face
    drawCircle(fill, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.50f))
    drawCircle(stroke, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(strokeWidth))

    // Friendly eyes & nose
    drawCircle(stroke, radius = w * 0.025f, center = Offset(w * 0.44f, h * 0.47f))
    drawCircle(stroke, radius = w * 0.025f, center = Offset(w * 0.56f, h * 0.47f))
    drawOval(stroke, topLeft = Offset(w * 0.46f, h * 0.52f), size = Size(w * 0.08f, h * 0.05f))

    // Royal Crown on top
    val crown = Path().apply {
        moveTo(w * 0.36f, h * 0.28f)
        lineTo(w * 0.34f, h * 0.14f)
        lineTo(w * 0.44f, h * 0.22f)
        lineTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.56f, h * 0.22f)
        lineTo(w * 0.66f, h * 0.14f)
        lineTo(w * 0.64f, h * 0.28f)
        close()
    }
    drawPath(crown, accent)
    drawPath(crown, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
}

@Preview(showBackground = true)
@Composable
private fun ChessPieceArtPreview() {
    ChessPieceArt(
        piece = Piece(PieceColor.WHITE, PieceType.ROOK),
        modifier = Modifier.size(64.dp),
    )
}
