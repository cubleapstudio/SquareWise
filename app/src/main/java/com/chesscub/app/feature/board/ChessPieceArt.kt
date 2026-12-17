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
import com.chesscub.app.theme.MidnightPieceDetail
import com.chesscub.app.theme.MidnightPieceFill
import com.chesscub.app.theme.MidnightPieceStroke
import com.chesscub.app.theme.SunnyGold
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType

/**
 * Clean, high-contrast classic chess piece silhouettes for fast 8x8 board readability.
 */
@Composable
fun ChessPieceArt(
    piece: Piece,
    modifier: Modifier = Modifier,
) {
    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) IvoryPieceFill else MidnightPieceFill
    val stroke = if (isWhite) IvoryPieceStroke else MidnightPieceStroke
    val detail = if (isWhite) IvoryPieceStroke else MidnightPieceDetail
    val accent = if (isWhite) SunnyGold else Color(0xFF56B4E9)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.055f).coerceAtLeast(1.8f)

        drawOval(
            color = Color.Black.copy(alpha = 0.20f),
            topLeft = Offset(w * 0.18f, h * 0.84f),
            size = Size(w * 0.64f, h * 0.10f),
        )

        when (piece.type) {
            PieceType.PAWN -> drawClassicPawn(w, h, fill, stroke, sw)
            PieceType.ROOK -> drawClassicRook(w, h, fill, stroke, detail, sw)
            PieceType.KNIGHT -> drawClassicKnight(w, h, fill, stroke, detail, accent, sw)
            PieceType.BISHOP -> drawClassicBishop(w, h, fill, stroke, detail, accent, sw)
            PieceType.QUEEN -> drawClassicQueen(w, h, fill, stroke, accent, sw)
            PieceType.KING -> drawClassicKing(w, h, fill, stroke, detail, accent, sw)
        }
    }
}

private fun DrawScope.drawPedestal(w: Float, h: Float, fill: Color, stroke: Color, sw: Float) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.22f, h * 0.75f),
        size = Size(w * 0.56f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.22f, h * 0.75f),
        size = Size(w * 0.56f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        style = Stroke(width = sw),
    )
}

private fun DrawScope.drawClassicPawn(w: Float, h: Float, fill: Color, stroke: Color, sw: Float) {
    drawPedestal(w, h, fill, stroke, sw)
    val body = Path().apply {
        moveTo(w * 0.30f, h * 0.75f)
        cubicTo(w * 0.34f, h * 0.58f, w * 0.40f, h * 0.48f, w * 0.42f, h * 0.44f)
        lineTo(w * 0.58f, h * 0.44f)
        cubicTo(w * 0.60f, h * 0.48f, w * 0.66f, h * 0.58f, w * 0.70f, h * 0.75f)
        close()
    }
    drawPath(body, fill)
    drawPath(body, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Collar ring
    drawRoundRect(fill, Offset(w * 0.36f, h * 0.40f), Size(w * 0.28f, h * 0.07f), CornerRadius(w * 0.03f, w * 0.03f))
    drawRoundRect(stroke, Offset(w * 0.36f, h * 0.40f), Size(w * 0.28f, h * 0.07f), CornerRadius(w * 0.03f, w * 0.03f), Stroke(sw))

    // Head
    drawCircle(fill, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.28f))
    drawCircle(stroke, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.28f), style = Stroke(sw))
}

private fun DrawScope.drawClassicRook(w: Float, h: Float, fill: Color, stroke: Color, detail: Color, sw: Float) {
    drawPedestal(w, h, fill, stroke, sw)
    val tower = Path().apply {
        moveTo(w * 0.28f, h * 0.75f)
        lineTo(w * 0.33f, h * 0.36f)
        lineTo(w * 0.26f, h * 0.31f)
        lineTo(w * 0.26f, h * 0.16f)
        lineTo(w * 0.36f, h * 0.16f)
        lineTo(w * 0.36f, h * 0.24f)
        lineTo(w * 0.45f, h * 0.24f)
        lineTo(w * 0.45f, h * 0.16f)
        lineTo(w * 0.55f, h * 0.16f)
        lineTo(w * 0.55f, h * 0.24f)
        lineTo(w * 0.64f, h * 0.24f)
        lineTo(w * 0.64f, h * 0.16f)
        lineTo(w * 0.74f, h * 0.16f)
        lineTo(w * 0.74f, h * 0.31f)
        lineTo(w * 0.67f, h * 0.36f)
        lineTo(w * 0.72f, h * 0.75f)
        close()
    }
    drawPath(tower, fill)
    drawPath(tower, stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawLine(detail, Offset(w * 0.34f, h * 0.37f), Offset(w * 0.66f, h * 0.37f), strokeWidth = sw * 0.8f)
}

private fun DrawScope.drawClassicKnight(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    detail: Color,
    accent: Color,
    sw: Float,
) {
    drawPedestal(w, h, fill, stroke, sw)
    val mane = Path().apply {
        moveTo(w * 0.48f, h * 0.16f)
        cubicTo(w * 0.74f, h * 0.26f, w * 0.76f, h * 0.56f, w * 0.68f, h * 0.75f)
        lineTo(w * 0.54f, h * 0.75f)
        close()
    }
    drawPath(mane, accent)
    drawPath(mane, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    val head = Path().apply {
        moveTo(w * 0.30f, h * 0.75f)
        lineTo(w * 0.35f, h * 0.48f)
        lineTo(w * 0.20f, h * 0.46f)
        lineTo(w * 0.22f, h * 0.34f)
        lineTo(w * 0.38f, h * 0.22f)
        lineTo(w * 0.44f, h * 0.12f)
        lineTo(w * 0.52f, h * 0.20f)
        cubicTo(w * 0.66f, h * 0.28f, w * 0.66f, h * 0.55f, w * 0.64f, h * 0.75f)
        close()
    }
    drawPath(head, fill)
    drawPath(head, stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawCircle(detail, radius = w * 0.03f, center = Offset(w * 0.39f, h * 0.32f))
}

private fun DrawScope.drawClassicBishop(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    detail: Color,
    accent: Color,
    sw: Float,
) {
    drawPedestal(w, h, fill, stroke, sw)
    val mitre = Path().apply {
        moveTo(w * 0.28f, h * 0.75f)
        cubicTo(w * 0.28f, h * 0.50f, w * 0.34f, h * 0.32f, w * 0.50f, h * 0.18f)
        cubicTo(w * 0.66f, h * 0.32f, w * 0.72f, h * 0.50f, w * 0.72f, h * 0.75f)
        close()
    }
    drawPath(mitre, fill)
    drawPath(mitre, stroke, style = Stroke(sw, join = StrokeJoin.Round))
    // Classic mitre slash
    drawLine(detail, Offset(w * 0.44f, h * 0.34f), Offset(w * 0.58f, h * 0.46f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
    // Top finial orb
    drawCircle(accent, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.13f))
    drawCircle(stroke, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.13f), style = Stroke(sw * 0.8f))
}

private fun DrawScope.drawClassicQueen(w: Float, h: Float, fill: Color, stroke: Color, accent: Color, sw: Float) {
    drawPedestal(w, h, fill, stroke, sw)
    val crown = Path().apply {
        moveTo(w * 0.28f, h * 0.75f)
        lineTo(w * 0.20f, h * 0.24f)
        lineTo(w * 0.38f, h * 0.44f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.62f, h * 0.44f)
        lineTo(w * 0.80f, h * 0.24f)
        lineTo(w * 0.72f, h * 0.75f)
        close()
    }
    drawPath(crown, fill)
    drawPath(crown, stroke, style = Stroke(sw, join = StrokeJoin.Round))

    for (pt in listOf(Offset(w * 0.20f, h * 0.22f), Offset(w * 0.50f, h * 0.14f), Offset(w * 0.80f, h * 0.22f))) {
        drawCircle(accent, radius = w * 0.048f, center = pt)
        drawCircle(stroke, radius = w * 0.048f, center = pt, style = Stroke(sw * 0.7f))
    }
}

private fun DrawScope.drawClassicKing(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    detail: Color,
    accent: Color,
    sw: Float,
) {
    drawPedestal(w, h, fill, stroke, sw)
    // Tall Cross Finial
    drawLine(accent, Offset(w * 0.50f, h * 0.06f), Offset(w * 0.50f, h * 0.26f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
    drawLine(accent, Offset(w * 0.40f, h * 0.13f), Offset(w * 0.60f, h * 0.13f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)

    // Wide Royal Crown Body (distinct curved shoulders + center dome, NOT a flat rook)
    val kingBody = Path().apply {
        moveTo(w * 0.26f, h * 0.75f)
        cubicTo(w * 0.18f, h * 0.46f, w * 0.24f, h * 0.26f, w * 0.40f, h * 0.30f)
        lineTo(w * 0.50f, h * 0.24f)
        lineTo(w * 0.60f, h * 0.30f)
        cubicTo(w * 0.76f, h * 0.26f, w * 0.82f, h * 0.46f, w * 0.74f, h * 0.75f)
        close()
    }
    drawPath(kingBody, fill)
    drawPath(kingBody, stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawLine(detail, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.70f), strokeWidth = sw * 0.75f)
}

@Preview(showBackground = true)
@Composable
private fun ChessPieceArtPreview() {
    ChessPieceArt(
        piece = Piece(PieceColor.BLACK, PieceType.KING),
        modifier = Modifier.size(64.dp),
    )
}
