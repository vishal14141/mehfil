package com.mehfil.app.feature.room

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

data class GiftShow(val id: String, val giftId: String, val giftName: String, val sender: String)

@Composable
fun GiftAnimationOverlay(show: GiftShow, onFinished: () -> Unit) {
    val progress = remember(show.id) { Animatable(0f) }
    LaunchedEffect(show.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1800, easing = LinearEasing))
        onFinished()
    }
    val t = progress.value
    val fade = when {
        t < 0.12f -> t / 0.12f
        t > 0.82f -> ((1f - t) / 0.18f).coerceIn(0f, 1f)
        else -> 1f
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.46f
            when (show.giftId) {
                "chai" -> drawTea(cx, cy, t, fade)
                "rose", "bouquet" -> drawBloom(cx, cy, t, fade, if (show.giftId == "rose") Color(0xFFE23B4A) else Color(0xFFFF7AA2))
                "heart" -> drawHeartGift(cx, cy, t, fade)
                "crown", "throne" -> drawCrownGift(cx, cy, t, fade)
                "diamond", "necklace" -> drawSpark(cx, cy, t, fade, Color(0xFF7ED0FF))
                "diya" -> drawFlame(cx, cy, t, fade)
                else -> drawBurst(cx, cy, t, fade)
            }
        }
        Text(
            "${show.sender} sent ${show.giftName}",
            color = Color.White.copy(alpha = fade),
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTea(cx: Float, cy: Float, t: Float, fade: Float) {
    val glassW = 92.dp.toPx()
    val glassH = 118.dp.toPx()
    val left = cx - glassW / 2f
    val top = cy - glassH / 2f
    val fill = ((t - 0.18f) / 0.5f).coerceIn(0f, 1f)
    val glass = Path().apply {
        moveTo(left + 10.dp.toPx(), top)
        lineTo(left + glassW - 10.dp.toPx(), top)
        lineTo(left + glassW - 22.dp.toPx(), top + glassH)
        lineTo(left + 22.dp.toPx(), top + glassH)
        close()
    }
    drawPath(glass, Color.White.copy(alpha = 0.18f * fade))
    clipPath(glass) {
        val liquidTop = top + glassH - (glassH - 16.dp.toPx()) * fill
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFFC9843A), Color(0xFF8A4B1F), Color(0xFF5C2E12))),
            topLeft = Offset(left, liquidTop),
            size = Size(glassW, top + glassH - liquidTop),
            alpha = fade,
        )
        drawOval(
            Color(0xFFE7B56A).copy(alpha = 0.85f * fade),
            topLeft = Offset(left + 16.dp.toPx(), liquidTop - 6.dp.toPx()),
            size = Size(glassW - 32.dp.toPx(), 12.dp.toPx()),
        )
    }
    drawPath(glass, Color.White.copy(alpha = 0.9f * fade), style = Stroke(width = 4.dp.toPx()))
    drawArc(
        Color.White.copy(alpha = 0.85f * fade),
        startAngle = -70f,
        sweepAngle = 220f,
        useCenter = false,
        topLeft = Offset(left + glassW - 18.dp.toPx(), cy - 18.dp.toPx()),
        size = Size(36.dp.toPx(), 48.dp.toPx()),
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
    )
    if (t in 0.08f..0.72f) {
        val pour = ((t - 0.08f) / 0.5f).coerceIn(0f, 1f)
        val streamTop = cy - 150.dp.toPx()
        val streamBottom = top + 18.dp.toPx() + (glassH * 0.35f * (1f - fill))
        val sway = sin(t * 18f) * 3.dp.toPx()
        drawLine(
            Brush.verticalGradient(listOf(Color(0x00C9843A), Color(0xFFB56A2B), Color(0xFF8A4B1F))),
            start = Offset(cx + 28.dp.toPx() + sway, streamTop),
            end = Offset(cx + sway, streamBottom),
            strokeWidth = (7.dp.toPx() * (1f - pour * 0.25f)),
            cap = StrokeCap.Round,
            alpha = fade,
        )
        drawRoundRect(
            Color(0xFFD7A15A).copy(alpha = fade),
            topLeft = Offset(cx + 8.dp.toPx(), streamTop - 18.dp.toPx()),
            size = Size(54.dp.toPx(), 22.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx()),
        )
    }
    if (fill > 0.55f) {
        repeat(3) { index ->
            val rise = ((t * 1.4f + index * 0.2f) % 1f)
            drawCircle(
                Color.White.copy(alpha = (0.35f - rise * 0.3f) * fade),
                radius = (4 + index).dp.toPx(),
                center = Offset(cx - 10.dp.toPx() + index * 12.dp.toPx(), top - rise * 36.dp.toPx()),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBloom(cx: Float, cy: Float, t: Float, fade: Float, color: Color) {
    val open = (t / 0.45f).coerceIn(0f, 1f)
    repeat(6) { index ->
        val angle = Math.toRadians((index * 60).toDouble())
        drawCircle(
            color.copy(alpha = 0.9f * fade),
            radius = 22.dp.toPx() * open,
            center = Offset(cx + kotlin.math.cos(angle).toFloat() * 28.dp.toPx() * open, cy + kotlin.math.sin(angle).toFloat() * 28.dp.toPx() * open),
        )
    }
    drawCircle(Color(0xFFFFE08A).copy(alpha = fade), radius = 12.dp.toPx() * open, center = Offset(cx, cy))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeartGift(cx: Float, cy: Float, t: Float, fade: Float) {
    val scale = 0.7f + 0.3f * sin(t * Math.PI).toFloat()
    val path = Path().apply {
        moveTo(cx, cy + 28.dp.toPx() * scale)
        cubicTo(cx - 70.dp.toPx() * scale, cy - 10.dp.toPx(), cx - 28.dp.toPx(), cy - 48.dp.toPx() * scale, cx, cy - 16.dp.toPx())
        cubicTo(cx + 28.dp.toPx(), cy - 48.dp.toPx() * scale, cx + 70.dp.toPx() * scale, cy - 10.dp.toPx(), cx, cy + 28.dp.toPx() * scale)
        close()
    }
    drawPath(path, Color(0xFFFF4D8D).copy(alpha = fade))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrownGift(cx: Float, cy: Float, t: Float, fade: Float) {
    val drop = (1f - (t / 0.35f).coerceIn(0f, 1f)) * 40.dp.toPx()
    val path = Path().apply {
        moveTo(cx - 48.dp.toPx(), cy + 18.dp.toPx() - drop)
        lineTo(cx - 36.dp.toPx(), cy - 22.dp.toPx() - drop)
        lineTo(cx - 12.dp.toPx(), cy + 2.dp.toPx() - drop)
        lineTo(cx, cy - 32.dp.toPx() - drop)
        lineTo(cx + 12.dp.toPx(), cy + 2.dp.toPx() - drop)
        lineTo(cx + 36.dp.toPx(), cy - 22.dp.toPx() - drop)
        lineTo(cx + 48.dp.toPx(), cy + 18.dp.toPx() - drop)
        close()
    }
    drawPath(path, Color(0xFFFFC14D).copy(alpha = fade))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpark(cx: Float, cy: Float, t: Float, fade: Float, color: Color) {
    val spin = t * 180f
    repeat(8) { index ->
        val angle = Math.toRadians((spin + index * 45).toDouble())
        drawLine(
            color.copy(alpha = fade),
            Offset(cx, cy),
            Offset(cx + kotlin.math.cos(angle).toFloat() * 54.dp.toPx(), cy + kotlin.math.sin(angle).toFloat() * 54.dp.toPx()),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
    drawCircle(Color.White.copy(alpha = fade), 10.dp.toPx(), Offset(cx, cy))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlame(cx: Float, cy: Float, t: Float, fade: Float) {
    val flicker = 1f + 0.08f * sin(t * 30f)
    drawOval(Color(0xFFFFC14D).copy(alpha = fade), Offset(cx - 16.dp.toPx(), cy - 36.dp.toPx() * flicker), Size(32.dp.toPx(), 52.dp.toPx() * flicker))
    drawOval(Color(0xFFFFF3C4).copy(alpha = fade), Offset(cx - 7.dp.toPx(), cy - 18.dp.toPx()), Size(14.dp.toPx(), 24.dp.toPx()))
    drawRoundRect(Color(0xFFB56A2B).copy(alpha = fade), Offset(cx - 22.dp.toPx(), cy + 16.dp.toPx()), Size(44.dp.toPx(), 16.dp.toPx()), CornerRadius(6.dp.toPx()))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBurst(cx: Float, cy: Float, t: Float, fade: Float) {
    val radius = 20.dp.toPx() + t * 50.dp.toPx()
    drawCircle(Color(0xFFFFC14D).copy(alpha = 0.35f * fade), radius, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = fade), 16.dp.toPx(), Offset(cx, cy))
}
