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
import androidx.compose.ui.graphics.drawscope.rotate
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

enum class CharacterPose {
    IDLE,
    ATTACK,
    SURPRISED,
}

private data class CharacterPalette(
    val body: Color,
    val bodyShade: Color,
    val stroke: Color,
    val detail: Color,
    val accent: Color,
    val skin: Color,
    val hairOrMane: Color,
    val cloak: Color,
)

@Composable
fun ChessPieceArt(
    piece: Piece,
    modifier: Modifier = Modifier,
    pose: CharacterPose = CharacterPose.IDLE,
    animPhase: Float = 0f,
) {
    val isWhite = piece.color == PieceColor.WHITE
    val palette = if (isWhite) {
        CharacterPalette(
            body = IvoryPieceFill,
            bodyShade = Color(0xFFE7DBC6),
            stroke = IvoryPieceStroke,
            detail = IvoryPieceStroke,
            accent = SunnyGold,
            skin = Color(0xFFFFDFC4),
            hairOrMane = Color(0xFFB86B35),
            cloak = Color(0xFFD9534F),
        )
    } else {
        CharacterPalette(
            body = MidnightPieceFill,
            bodyShade = Color(0xFF172028),
            stroke = MidnightPieceStroke,
            detail = MidnightPieceDetail,
            accent = Color(0xFF56B4E9),
            skin = Color(0xFFECC1A1),
            hairOrMane = Color(0xFF181C24),
            cloak = Color(0xFF4B3F72),
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.048f).coerceAtLeast(1.8f)

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.16f, h * 0.86f),
            size = Size(w * 0.68f, h * 0.10f),
        )

        when (piece.type) {
            PieceType.PAWN -> drawSoldierCharacter(w, h, palette, sw, pose, animPhase)
            PieceType.ROOK -> drawElephantCharacter(w, h, palette, sw, pose, animPhase)
            PieceType.KNIGHT -> drawHorseCharacter(w, h, palette, sw, pose, animPhase)
            PieceType.BISHOP -> drawWizardCharacter(w, h, palette, sw, pose, animPhase)
            PieceType.QUEEN -> drawQueenWomanCharacter(w, h, palette, sw, pose, animPhase)
            PieceType.KING -> drawLionKingCharacter(w, h, palette, sw, pose, animPhase)
        }
    }
}

private fun DrawScope.drawCharacterEyes(
    cx1: Float,
    cx2: Float,
    cy: Float,
    r: Float,
    pose: CharacterPose,
    pupilColor: Color,
) {
    when (pose) {
        CharacterPose.SURPRISED -> {
            // Wide cartoon O-eyes
            drawCircle(Color.White, radius = r * 1.6f, center = Offset(cx1, cy))
            drawCircle(Color.Black, radius = r * 0.7f, center = Offset(cx1, cy))
            drawCircle(Color.White, radius = r * 1.6f, center = Offset(cx2, cy))
            drawCircle(Color.Black, radius = r * 0.7f, center = Offset(cx2, cy))
        }
        CharacterPose.ATTACK -> {
            drawCircle(Color.White, radius = r * 1.3f, center = Offset(cx1, cy))
            drawCircle(pupilColor, radius = r * 0.75f, center = Offset(cx1 + r * 0.3f, cy))
            drawCircle(Color.White, radius = r * 1.3f, center = Offset(cx2, cy))
            drawCircle(pupilColor, radius = r * 0.75f, center = Offset(cx2 + r * 0.3f, cy))
        }
        CharacterPose.IDLE -> {
            drawCircle(pupilColor, radius = r, center = Offset(cx1, cy))
            drawCircle(Color.White, radius = r * 0.38f, center = Offset(cx1 - r * 0.25f, cy - r * 0.25f))
            drawCircle(pupilColor, radius = r, center = Offset(cx2, cy))
            drawCircle(Color.White, radius = r * 0.38f, center = Offset(cx2 - r * 0.25f, cy - r * 0.25f))
        }
    }
}

/** Little Royal Soldier with helmet, rosy face, tunic, and round shield */
private fun DrawScope.drawSoldierCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    // Boots
    drawOval(p.stroke, Offset(w * 0.32f, h * 0.80f), Size(w * 0.14f, h * 0.09f))
    drawOval(p.stroke, Offset(w * 0.54f, h * 0.80f), Size(w * 0.14f, h * 0.09f))

    // Tunic body
    val tunic = Path().apply {
        moveTo(w * 0.30f, h * 0.82f)
        lineTo(w * 0.36f, h * 0.50f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.70f, h * 0.82f)
        close()
    }
    drawPath(tunic, p.body)
    drawPath(tunic, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Belt
    drawRect(p.accent, topLeft = Offset(w * 0.33f, h * 0.66f), size = Size(w * 0.34f, h * 0.06f))

    // Face
    drawCircle(p.skin, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.38f))
    drawCircle(p.stroke, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.38f), style = Stroke(sw))

    // Helmet dome + plume
    val helmet = Path().apply {
        moveTo(w * 0.32f, h * 0.36f)
        cubicTo(w * 0.32f, h * 0.16f, w * 0.68f, h * 0.16f, w * 0.68f, h * 0.36f)
        close()
    }
    drawPath(helmet, p.bodyShade)
    drawPath(helmet, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawOval(p.cloak, Offset(w * 0.43f, h * 0.10f), Size(w * 0.14f, h * 0.10f))

    drawCharacterEyes(w * 0.44f, w * 0.56f, h * 0.40f, w * 0.028f, pose, Color(0xFF1A1A1A))

    // Round Shield (pushes forward on ATTACK)
    val shieldShift = if (pose == CharacterPose.ATTACK) w * 0.08f * animPhase else 0f
    drawCircle(p.accent, radius = w * 0.13f, center = Offset(w * 0.68f + shieldShift, h * 0.64f))
    drawCircle(p.stroke, radius = w * 0.13f, center = Offset(w * 0.68f + shieldShift, h * 0.64f), style = Stroke(sw))
    drawCircle(p.cloak, radius = w * 0.06f, center = Offset(w * 0.68f + shieldShift, h * 0.64f))
}

/** Full Armored Elephant character: big ears, ivory tusks, curved trunk, royal saddle, 4 sturdy legs */
private fun DrawScope.drawElephantCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    val elephantSkin = if (p.body == IvoryPieceFill) Color(0xFFDCE2E8) else Color(0xFF3E4E5E)
    val elephantDark = if (p.body == IvoryPieceFill) Color(0xFFB8C4D0) else Color(0xFF283440)

    // Sturdy elephant legs
    val frontLegLift = if (pose == CharacterPose.ATTACK) -h * 0.08f * animPhase else 0f
    drawRoundRect(elephantDark, Offset(w * 0.22f, h * 0.66f), Size(w * 0.15f, h * 0.22f), CornerRadius(w * 0.05f, w * 0.05f))
    drawRoundRect(p.stroke, Offset(w * 0.22f, h * 0.66f), Size(w * 0.15f, h * 0.22f), CornerRadius(w * 0.05f, w * 0.05f), Stroke(sw))
    drawRoundRect(elephantSkin, Offset(w * 0.60f, h * 0.66f + frontLegLift), Size(w * 0.15f, h * 0.22f), CornerRadius(w * 0.05f, w * 0.05f))
    drawRoundRect(p.stroke, Offset(w * 0.60f, h * 0.66f + frontLegLift), Size(w * 0.15f, h * 0.22f), CornerRadius(w * 0.05f, w * 0.05f), Stroke(sw))

    // Plump elephant body
    drawOval(elephantSkin, Offset(w * 0.18f, h * 0.36f), Size(w * 0.54f, h * 0.40f))
    drawOval(p.stroke, Offset(w * 0.18f, h * 0.36f), Size(w * 0.54f, h * 0.40f), style = Stroke(sw))

    // Royal saddle blanket + mini turret badge on back
    drawRoundRect(p.cloak, Offset(w * 0.26f, h * 0.35f), Size(w * 0.32f, h * 0.20f), CornerRadius(w * 0.06f, w * 0.06f))
    drawRoundRect(p.accent, Offset(w * 0.33f, h * 0.25f), Size(w * 0.18f, h * 0.12f), CornerRadius(w * 0.03f, w * 0.03f))
    drawRoundRect(p.stroke, Offset(w * 0.33f, h * 0.25f), Size(w * 0.18f, h * 0.12f), CornerRadius(w * 0.03f, w * 0.03f), Stroke(sw * 0.8f))

    // Big flapping ear
    drawOval(elephantDark, Offset(w * 0.42f, h * 0.26f), Size(w * 0.22f, h * 0.28f))
    drawOval(p.stroke, Offset(w * 0.42f, h * 0.26f), Size(w * 0.22f, h * 0.28f), style = Stroke(sw))

    // Elephant head
    drawCircle(elephantSkin, radius = w * 0.18f, center = Offset(w * 0.65f, h * 0.38f))
    drawCircle(p.stroke, radius = w * 0.18f, center = Offset(w * 0.65f, h * 0.38f), style = Stroke(sw))

    // White ivory tusk
    val tusk = Path().apply {
        moveTo(w * 0.72f, h * 0.46f)
        cubicTo(w * 0.84f, h * 0.52f, w * 0.88f, h * 0.44f, w * 0.86f, h * 0.38f)
    }
    drawPath(tusk, Color(0xFFFFFBE8), style = Stroke(sw * 1.4f, cap = StrokeCap.Round))
    drawPath(tusk, p.stroke, style = Stroke(sw * 0.5f, cap = StrokeCap.Round))

    // Expressive curved trunk (raises high when trumpeting/charging!)
    val trunkTipY = if (pose == CharacterPose.ATTACK) h * 0.22f else h * 0.44f
    val trunk = Path().apply {
        moveTo(w * 0.78f, h * 0.40f)
        cubicTo(w * 0.94f, h * 0.48f, w * 0.92f, h * 0.66f, w * 0.84f, trunkTipY)
    }
    drawPath(trunk, elephantSkin, style = Stroke(sw * 2.2f, cap = StrokeCap.Round))
    drawPath(trunk, p.stroke, style = Stroke(sw * 0.7f, cap = StrokeCap.Round))

    drawCharacterEyes(w * 0.62f, w * 0.70f, h * 0.35f, w * 0.028f, pose, Color(0xFF1A1A1A))
}

/** Brave Warhorse character */
private fun DrawScope.drawHorseCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    val horseCoat = if (p.body == IvoryPieceFill) Color(0xFFF6EFE2) else Color(0xFF334150)
    // Flowing mane
    val mane = Path().apply {
        moveTo(w * 0.44f, h * 0.16f)
        cubicTo(w * 0.24f, h * 0.26f, w * 0.22f, h * 0.56f, w * 0.30f, h * 0.74f)
        lineTo(w * 0.44f, h * 0.74f)
        close()
    }
    drawPath(mane, p.hairOrMane)
    drawPath(mane, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Chest armor + neck + snout facing right
    val horse = Path().apply {
        moveTo(w * 0.34f, h * 0.84f)
        lineTo(w * 0.36f, h * 0.44f)
        lineTo(w * 0.46f, h * 0.12f) // ear
        lineTo(w * 0.56f, h * 0.22f)
        lineTo(w * 0.78f, h * 0.34f)
        lineTo(w * 0.76f, h * 0.46f)
        lineTo(w * 0.58f, h * 0.46f)
        cubicTo(w * 0.64f, h * 0.60f, w * 0.68f, h * 0.72f, w * 0.66f, h * 0.84f)
        close()
    }
    drawPath(horse, horseCoat)
    drawPath(horse, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Royal bridle / crest
    drawOval(p.accent, Offset(w * 0.42f, h * 0.60f), Size(w * 0.20f, h * 0.14f))
    drawCharacterEyes(w * 0.54f, w * 0.60f, h * 0.31f, w * 0.026f, pose, Color(0xFF1A1A1A))
}

/** Wise Wizard Bishop with pointed starry hat, beard, robe, and glowing staff */
private fun DrawScope.drawWizardCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    // Flowing wizard robe
    val robe = Path().apply {
        moveTo(w * 0.24f, h * 0.84f)
        lineTo(w * 0.36f, h * 0.44f)
        lineTo(w * 0.64f, h * 0.44f)
        lineTo(w * 0.76f, h * 0.84f)
        close()
    }
    drawPath(robe, p.cloak)
    drawPath(robe, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Face + friendly white beard
    drawCircle(p.skin, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.39f))
    val beard = Path().apply {
        moveTo(w * 0.37f, h * 0.43f)
        lineTo(w * 0.50f, h * 0.64f)
        lineTo(w * 0.63f, h * 0.43f)
        close()
    }
    drawPath(beard, Color(0xFFFDFDFD))
    drawPath(beard, p.stroke, style = Stroke(sw * 0.8f, join = StrokeJoin.Round))

    // Pointed wizard hat
    val hat = Path().apply {
        moveTo(w * 0.24f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.76f, h * 0.34f)
        close()
    }
    drawPath(hat, p.body)
    drawPath(hat, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawCircle(p.accent, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.23f))

    drawCharacterEyes(w * 0.45f, w * 0.55f, h * 0.38f, w * 0.025f, pose, Color(0xFF1A1A1A))

    // Glowing magic staff
    val staffAngle = if (pose == CharacterPose.ATTACK) -22f * animPhase else 0f
    rotate(staffAngle, pivot = Offset(w * 0.78f, h * 0.72f)) {
        drawLine(p.stroke, Offset(w * 0.78f, h * 0.84f), Offset(w * 0.78f, h * 0.34f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
        drawCircle(p.accent, radius = w * 0.06f, center = Offset(w * 0.78f, h * 0.31f))
    }
}

/** Animated Royal Queen Woman: expressive face, flowing hair, tiara crown, royal gown, and scepter */
private fun DrawScope.drawQueenWomanCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    // Flowing hair behind head
    drawOval(p.hairOrMane, Offset(w * 0.28f, h * 0.24f), Size(w * 0.44f, h * 0.38f))
    drawOval(p.stroke, Offset(w * 0.28f, h * 0.24f), Size(w * 0.44f, h * 0.38f), style = Stroke(sw))

    // Royal Gown
    val gown = Path().apply {
        moveTo(w * 0.20f, h * 0.84f)
        lineTo(w * 0.36f, h * 0.48f)
        lineTo(w * 0.64f, h * 0.48f)
        lineTo(w * 0.80f, h * 0.84f)
        close()
    }
    drawPath(gown, p.body)
    drawPath(gown, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Royal sash
    val sash = Path().apply {
        moveTo(w * 0.38f, h * 0.48f)
        lineTo(w * 0.62f, h * 0.84f)
        lineTo(w * 0.50f, h * 0.84f)
        lineTo(w * 0.34f, h * 0.56f)
        close()
    }
    drawPath(sash, p.cloak)

    // Queen's face
    drawCircle(p.skin, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.38f))
    drawCircle(p.stroke, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.38f), style = Stroke(sw * 0.9f))

    // Rosy cheeks & gentle smile
    drawCircle(Color(0xFFFF9AA2).copy(alpha = 0.6f), radius = w * 0.03f, center = Offset(w * 0.41f, h * 0.42f))
    drawCircle(Color(0xFFFF9AA2).copy(alpha = 0.6f), radius = w * 0.03f, center = Offset(w * 0.59f, h * 0.42f))
    drawCharacterEyes(w * 0.44f, w * 0.56f, h * 0.37f, w * 0.026f, pose, Color(0xFF1A1A1A))

    // Jeweled Royal Tiara Crown
    val crown = Path().apply {
        moveTo(w * 0.33f, h * 0.27f)
        lineTo(w * 0.30f, h * 0.14f)
        lineTo(w * 0.42f, h * 0.21f)
        lineTo(w * 0.50f, h * 0.09f)
        lineTo(w * 0.58f, h * 0.21f)
        lineTo(w * 0.70f, h * 0.14f)
        lineTo(w * 0.67f, h * 0.27f)
        close()
    }
    drawPath(crown, p.accent)
    drawPath(crown, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Royal Scepter (waves forward on ATTACK)
    val scepterAngle = if (pose == CharacterPose.ATTACK) -28f * animPhase else 0f
    rotate(scepterAngle, pivot = Offset(w * 0.76f, h * 0.64f)) {
        drawLine(p.accent, Offset(w * 0.76f, h * 0.78f), Offset(w * 0.76f, h * 0.36f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
        drawCircle(p.cloak, radius = w * 0.055f, center = Offset(w * 0.76f, h * 0.33f))
        drawCircle(p.accent, radius = w * 0.055f, center = Offset(w * 0.76f, h * 0.33f), style = Stroke(sw * 0.7f))
    }
}

/** Noble Lion King character: wide royal cape, fluffy mane, expressive lion face, tall cross-crown */
private fun DrawScope.drawLionKingCharacter(
    w: Float,
    h: Float,
    p: CharacterPalette,
    sw: Float,
    pose: CharacterPose,
    animPhase: Float,
) {
    // Wide royal cape & tunic
    val cape = Path().apply {
        moveTo(w * 0.18f, h * 0.84f)
        lineTo(w * 0.32f, h * 0.48f)
        lineTo(w * 0.68f, h * 0.48f)
        lineTo(w * 0.82f, h * 0.84f)
        close()
    }
    drawPath(cape, p.cloak)
    drawPath(cape, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))

    // Fluffy Lion Mane
    drawCircle(p.accent, radius = w * 0.21f, center = Offset(w * 0.50f, h * 0.42f))
    drawCircle(p.stroke, radius = w * 0.21f, center = Offset(w * 0.50f, h * 0.42f), style = Stroke(sw))

    // Lion Face
    drawCircle(p.body, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.42f))
    drawCircle(p.stroke, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.42f), style = Stroke(sw * 0.9f))

    drawCharacterEyes(w * 0.44f, w * 0.56f, h * 0.40f, w * 0.027f, pose, Color(0xFF1A1A1A))
    // Lion nose
    drawOval(p.stroke, Offset(w * 0.46f, h * 0.45f), Size(w * 0.08f, h * 0.05f))

    // Tall Royal Cross Finial + Crown
    drawLine(p.accent, Offset(w * 0.50f, h * 0.04f), Offset(w * 0.50f, h * 0.18f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
    drawLine(p.accent, Offset(w * 0.42f, h * 0.09f), Offset(w * 0.58f, h * 0.09f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
    val crown = Path().apply {
        moveTo(w * 0.34f, h * 0.27f)
        lineTo(w * 0.32f, h * 0.15f)
        lineTo(w * 0.44f, h * 0.21f)
        lineTo(w * 0.50f, h * 0.13f)
        lineTo(w * 0.56f, h * 0.21f)
        lineTo(w * 0.68f, h * 0.15f)
        lineTo(w * 0.66f, h * 0.27f)
        close()
    }
    drawPath(crown, p.accent)
    drawPath(crown, p.stroke, style = Stroke(sw, join = StrokeJoin.Round))
}

@Preview(showBackground = true)
@Composable
private fun ChessPieceArtPreview() {
    ChessPieceArt(
        piece = Piece(PieceColor.WHITE, PieceType.QUEEN),
        modifier = Modifier.size(72.dp),
    )
}
