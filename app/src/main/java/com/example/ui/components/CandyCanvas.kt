package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.CandyColor
import com.example.game.SpecialType
import com.example.ui.theme.CandyBlue
import com.example.ui.theme.CandyBlueDark
import com.example.ui.theme.CandyBlueLight
import com.example.ui.theme.CandyGreen
import com.example.ui.theme.CandyGreenDark
import com.example.ui.theme.CandyGreenLight
import com.example.ui.theme.CandyOrange
import com.example.ui.theme.CandyOrangeDark
import com.example.ui.theme.CandyOrangeLight
import com.example.ui.theme.CandyPurple
import com.example.ui.theme.CandyPurpleDark
import com.example.ui.theme.CandyPurpleLight
import com.example.ui.theme.CandyRed
import com.example.ui.theme.CandyRedDark
import com.example.ui.theme.CandyRedLight
import com.example.ui.theme.CandyYellow
import com.example.ui.theme.CandyYellowDark
import com.example.ui.theme.CandyYellowLight
import com.example.ui.theme.ChocoDark
import com.example.ui.theme.ChocoLight
import kotlin.math.cos
import kotlin.math.sin

data class CandyPalette(
    val light: Color,
    val base: Color,
    val dark: Color,
)

fun CandyColor.palette(): CandyPalette = when (this) {
    CandyColor.RED -> CandyPalette(CandyRedLight, CandyRed, CandyRedDark)
    CandyColor.YELLOW -> CandyPalette(CandyYellowLight, CandyYellow, CandyYellowDark)
    CandyColor.GREEN -> CandyPalette(CandyGreenLight, CandyGreen, CandyGreenDark)
    CandyColor.BLUE -> CandyPalette(CandyBlueLight, CandyBlue, CandyBlueDark)
    CandyColor.PURPLE -> CandyPalette(CandyPurpleLight, CandyPurple, CandyPurpleDark)
    CandyColor.ORANGE -> CandyPalette(CandyOrangeLight, CandyOrange, CandyOrangeDark)
}

@Composable
fun CandyBadgeIcon(
    color: CandyColor,
    special: SpecialType = SpecialType.NONE,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        drawCandyPiece(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension * 0.44f,
            color = color,
            special = special,
        )
    }
}

fun DrawScope.drawCandyPiece(
    center: Offset,
    radius: Float,
    color: CandyColor,
    special: SpecialType = SpecialType.NONE,
    shimmerPhase: Float = 0f,
) {
    if (special == SpecialType.COLOR_BOMB) {
        drawColorBomb(center, radius, shimmerPhase)
        return
    }

    val pal = color.palette()
    val path = buildCandyPath(color, center, radius)

    // Soft grounded drop shadow
    drawCircle(
        color = pal.dark.copy(alpha = 0.25f),
        radius = radius * 0.90f,
        center = Offset(center.x, center.y + radius * 0.14f),
    )

    // Wrapped foil outer glow behind candy
    if (special == SpecialType.WRAPPED) {
        val pulse = 1.12f + 0.06f * sin(shimmerPhase * 6.28f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f), pal.light.copy(alpha = 0.7f), Color.White.copy(alpha = 0.9f)),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius),
            ),
            topLeft = Offset(center.x - radius * pulse, center.y - radius * pulse),
            size = Size(radius * 2f * pulse, radius * 2f * pulse),
            cornerRadius = CornerRadius(radius * 0.42f, radius * 0.42f),
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x - radius * pulse, center.y - radius * pulse),
            size = Size(radius * 2f * pulse, radius * 2f * pulse),
            cornerRadius = CornerRadius(radius * 0.42f, radius * 0.42f),
            style = Stroke(width = radius * 0.10f),
        )
    }

    // Glossy radial fill
    val fillBrush = Brush.radialGradient(
        colors = listOf(pal.light, pal.base, pal.dark),
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f),
        radius = radius * 1.45f,
    )
    drawPath(path = path, brush = fillBrush)

    // Crisp darker candy rim
    drawPath(
        path = path,
        color = pal.dark.copy(alpha = 0.65f),
        style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.4f), join = StrokeJoin.Round),
    )

    // Inner bright specular highlight clipped inside candy shape
    clipPath(path) {
        // Striped special glossy ribbons
        if (special == SpecialType.STRIPED_H || special == SpecialType.STRIPED_V) {
            val stripeColor = Color.White.copy(alpha = 0.86f)
            val thickness = radius * 0.24f
            if (special == SpecialType.STRIPED_H) {
                for (offset in listOf(-0.48f, 0f, 0.48f)) {
                    drawRect(
                        color = stripeColor,
                        topLeft = Offset(center.x - radius * 1.1f, center.y + offset * radius - thickness / 2f),
                        size = Size(radius * 2.2f, thickness),
                    )
                }
            } else {
                for (offset in listOf(-0.48f, 0f, 0.48f)) {
                    drawRect(
                        color = stripeColor,
                        topLeft = Offset(center.x + offset * radius - thickness / 2f, center.y - radius * 1.1f),
                        size = Size(thickness, radius * 2.2f),
                    )
                }
            }
        }

        // Top glossy jelly reflection oval
        drawOval(
            color = Color.White.copy(alpha = 0.68f),
            topLeft = Offset(center.x - radius * 0.62f, center.y - radius * 0.78f),
            size = Size(radius * 0.90f, radius * 0.44f),
        )
        // Secondary rim sparkle
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius * 0.13f,
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f),
        )
        // Bottom bounce light
        drawArc(
            color = pal.light.copy(alpha = 0.45f),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.72f),
            size = Size(radius * 1.44f, radius * 1.44f),
            style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round),
        )
    }

    // Wrapped ribbon star badge
    if (special == SpecialType.WRAPPED) {
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = radius * 0.24f,
            center = center,
        )
        drawCircle(
            color = pal.dark,
            radius = radius * 0.13f,
            center = center,
        )
    }
}

private fun DrawScope.drawColorBomb(
    center: Offset,
    radius: Float,
    shimmerPhase: Float,
) {
    // Ground shadow
    drawCircle(
        color = ChocoDark.copy(alpha = 0.35f),
        radius = radius * 0.95f,
        center = Offset(center.x, center.y + radius * 0.14f),
    )

    // Rainbow halo ring
    val haloColors = listOf(CandyRed, CandyYellow, CandyGreen, CandyBlue, CandyPurple, CandyOrange, CandyRed)
    drawCircle(
        brush = Brush.sweepGradient(colors = haloColors, center = center),
        radius = radius * (1.06f + 0.04f * sin(shimmerPhase * 6.28f)),
        center = center,
        style = Stroke(width = radius * 0.16f),
    )

    // Glossy chocolate truffle core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ChocoLight, ChocoDark, Color(0xFF2B1208)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.28f),
            radius = radius * 1.35f,
        ),
        radius = radius * 0.93f,
        center = center,
    )

    // Colorful sugar sprinkles
    val sprinkleColors = listOf(CandyRed, CandyYellow, CandyGreen, CandyBlue, CandyOrange, Color.White)
    for (i in 0 until 12) {
        val angle = (i * 30.0) * (Math.PI / 180.0) + shimmerPhase * 0.6
        val dist = if (i % 2 == 0) radius * 0.42f else radius * 0.66f
        val sx = center.x + (cos(angle) * dist).toFloat()
        val sy = center.y + (sin(angle) * dist).toFloat()
        drawCircle(
            color = sprinkleColors[i % sprinkleColors.size],
            radius = radius * 0.12f,
            center = Offset(sx, sy),
        )
    }

    // Top sheen
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(center.x - radius * 0.45f, center.y - radius * 0.68f),
        size = Size(radius * 0.62f, radius * 0.28f),
    )
}

private fun buildCandyPath(color: CandyColor, center: Offset, r: Float): Path {
    val cx = center.x
    val cy = center.y
    return when (color) {
        CandyColor.RED -> Path().apply {
            // Glossy strawberry heart
            moveTo(cx, cy + r * 0.92f)
            cubicTo(cx - r * 1.15f, cy + r * 0.28f, cx - r * 1.10f, cy - r * 0.85f, cx - r * 0.42f, cy - r * 0.85f)
            cubicTo(cx - r * 0.12f, cy - r * 0.85f, cx, cy - r * 0.55f, cx, cy - r * 0.45f)
            cubicTo(cx, cy - r * 0.55f, cx + r * 0.12f, cy - r * 0.85f, cx + r * 0.42f, cy - r * 0.85f)
            cubicTo(cx + r * 1.10f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.28f, cx, cy + r * 0.92f)
            close()
        }
        CandyColor.YELLOW -> Path().apply {
            // Plump lemon teardrop
            moveTo(cx, cy - r * 0.96f)
            cubicTo(cx + r * 0.68f, cy - r * 0.35f, cx + r * 0.98f, cy + r * 0.22f, cx + r * 0.68f, cy + r * 0.68f)
            cubicTo(cx + r * 0.38f, cy + r * 1.02f, cx - r * 0.38f, cy + r * 1.02f, cx - r * 0.68f, cy + r * 0.68f)
            cubicTo(cx - r * 0.98f, cy + r * 0.22f, cx - r * 0.68f, cy - r * 0.35f, cx, cy - r * 0.96f)
            close()
        }
        CandyColor.GREEN -> Path().apply {
            // Pillow-rounded emerald square gumdrop
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = cx - r * 0.86f,
                    top = cy - r * 0.86f,
                    right = cx + r * 0.86f,
                    bottom = cy + r * 0.86f,
                    cornerRadius = CornerRadius(r * 0.48f, r * 0.48f),
                )
            )
        }
        CandyColor.BLUE -> Path().apply {
            // Classic juicy blueberry sphere
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - r * 0.90f,
                    top = cy - r * 0.90f,
                    right = cx + r * 0.90f,
                    bottom = cy + r * 0.90f,
                )
            )
        }
        CandyColor.PURPLE -> Path().apply {
            // Rounded plum diamond gem
            val d = r * 0.96f
            moveTo(cx, cy - d)
            quadraticTo(cx + d * 0.32f, cy - d * 0.32f, cx + d, cy)
            quadraticTo(cx + d * 0.32f, cy + d * 0.32f, cx, cy + d)
            quadraticTo(cx - d * 0.32f, cy + d * 0.32f, cx - d, cy)
            quadraticTo(cx - d * 0.32f, cy - d * 0.32f, cx, cy - d)
            close()
        }
        CandyColor.ORANGE -> Path().apply {
            // Plump rounded tangerine hexagon
            val pts = (0 until 6).map { i ->
                val a = (60.0 * i - 30.0) * Math.PI / 180.0
                Offset(cx + (cos(a) * r * 0.94f).toFloat(), cy + (sin(a) * r * 0.94f).toFloat())
            }
            moveTo((pts[0].x + pts[5].x) / 2f, (pts[0].y + pts[5].y) / 2f)
            for (i in 0 until 6) {
                val p = pts[i]
                val next = pts[(i + 1) % 6]
                quadraticTo(p.x, p.y, (p.x + next.x) / 2f, (p.y + next.y) / 2f)
            }
            close()
        }
    }
}
