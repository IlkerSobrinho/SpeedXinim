package com.speedxinim.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class RaccoonMood {
    HAPPY,      // Celular leve e saudável
    CHILL,      // Tudo normal
    SLEEPY,     // RAM cheia / celular cansado
    CLEANING,   // Dando um respiro!
    DETECTIVE,  // Fazendo check-up de segurança
    SPEEDING    // Testando a internet (modo turbo!)
}

/**
 * Mascote animado "Xinim" — o guaxinim parceiro do SpeedXinim!
 */
@Composable
fun RaccoonMascot(
    mood: RaccoonMood,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "xinim_anim")

    val bounceY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    RaccoonMood.SPEEDING, RaccoonMood.CLEANING -> 420
                    RaccoonMood.SLEEPY -> 1800
                    else -> 1100
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    val sparkleAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle"
    )

    val tilt by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mood == RaccoonMood.SPEEDING) 300 else 1400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f + bounceY * (h / 160f)

        // Aura suave atrás do guaxinim
        val auraColor = when (mood) {
            RaccoonMood.HAPPY -> Color(0xFF00B894).copy(alpha = 0.16f)
            RaccoonMood.CHILL -> Color(0xFF38BDF8).copy(alpha = 0.16f)
            RaccoonMood.SLEEPY -> Color(0xFFF59E0B).copy(alpha = 0.18f)
            RaccoonMood.CLEANING -> Color(0xFF10B981).copy(alpha = 0.22f)
            RaccoonMood.DETECTIVE -> Color(0xFF0EA5E9).copy(alpha = 0.20f)
            RaccoonMood.SPEEDING -> Color(0xFF6C5CE7).copy(alpha = 0.22f)
        }
        drawCircle(
            color = auraColor,
            radius = w * 0.44f,
            center = Offset(cx, h * 0.52f)
        )

        // Linhas de velocidade no modo SPEEDING
        if (mood == RaccoonMood.SPEEDING) {
            val lineColor = Color(0xFF6C5CE7).copy(alpha = 0.55f)
            drawLine(
                color = lineColor,
                start = Offset(w * 0.05f, h * 0.36f),
                end = Offset(w * 0.20f, h * 0.36f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                start = Offset(w * 0.02f, h * 0.50f),
                end = Offset(w * 0.17f, h * 0.50f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineColor,
                start = Offset(w * 0.07f, h * 0.64f),
                end = Offset(w * 0.21f, h * 0.64f),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round
            )
        }

        // Rabinho listrado aparecendo do lado direito
        drawRaccoonTail(cx, cy, w, h)

        rotate(degrees = tilt, pivot = Offset(cx, cy)) {
            val furGray = Color(0xFF64748B)
            val furDark = Color(0xFF475569)
            val maskDark = Color(0xFF1E293B)
            val furLight = Color(0xFFF1F5F9)
            val earPink = Color(0xFFFDA4AF)

            // Orelha esquerda
            val leftEar = Path().apply {
                moveTo(cx - w * 0.27f, cy - h * 0.08f)
                lineTo(cx - w * 0.24f, cy - h * 0.34f)
                lineTo(cx - w * 0.06f, cy - h * 0.21f)
                close()
            }
            drawPath(leftEar, furDark)
            val leftEarInner = Path().apply {
                moveTo(cx - w * 0.23f, cy - h * 0.12f)
                lineTo(cx - w * 0.21f, cy - h * 0.28f)
                lineTo(cx - w * 0.10f, cy - h * 0.20f)
                close()
            }
            drawPath(leftEarInner, earPink)

            // Orelha direita
            val rightEar = Path().apply {
                moveTo(cx + w * 0.27f, cy - h * 0.08f)
                lineTo(cx + w * 0.24f, cy - h * 0.34f)
                lineTo(cx + w * 0.06f, cy - h * 0.21f)
                close()
            }
            drawPath(rightEar, furDark)
            val rightEarInner = Path().apply {
                moveTo(cx + w * 0.23f, cy - h * 0.12f)
                lineTo(cx + w * 0.21f, cy - h * 0.28f)
                lineTo(cx + w * 0.10f, cy - h * 0.20f)
                close()
            }
            drawPath(rightEarInner, earPink)

            // Cabeça principal (arredondada e fofa)
            drawOval(
                color = furGray,
                topLeft = Offset(cx - w * 0.33f, cy - h * 0.26f),
                size = Size(w * 0.66f, h * 0.54f)
            )

            // Bochechas fofinhas brancas
            drawOval(
                color = furLight,
                topLeft = Offset(cx - w * 0.31f, cy - h * 0.02f),
                size = Size(w * 0.28f, h * 0.24f)
            )
            drawOval(
                color = furLight,
                topLeft = Offset(cx + w * 0.03f, cy - h * 0.02f),
                size = Size(w * 0.28f, h * 0.24f)
            )

            // Máscara clássica de guaxinim
            drawOval(
                color = maskDark,
                topLeft = Offset(cx - w * 0.27f, cy - h * 0.11f),
                size = Size(w * 0.24f, h * 0.18f)
            )
            drawOval(
                color = maskDark,
                topLeft = Offset(cx + w * 0.03f, cy - h * 0.11f),
                size = Size(w * 0.24f, h * 0.18f)
            )

            // Faixa clarinha na testa
            drawRoundRect(
                color = furLight.copy(alpha = 0.85f),
                topLeft = Offset(cx - w * 0.035f, cy - h * 0.24f),
                size = Size(w * 0.07f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )

            // Olhos conforme o humor
            drawMoodEyes(mood, cx, cy, w, h)

            // Focinho branco
            drawOval(
                color = Color.White,
                topLeft = Offset(cx - w * 0.14f, cy + h * 0.02f),
                size = Size(w * 0.28f, h * 0.22f)
            )

            // Narizinho
            drawOval(
                color = maskDark,
                topLeft = Offset(cx - w * 0.055f, cy + h * 0.05f),
                size = Size(w * 0.11f, h * 0.075f)
            )
            // Brilho no nariz
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = w * 0.015f,
                center = Offset(cx - w * 0.02f, cy + h * 0.072f)
            )

            // Boquinha conforme o humor
            drawMoodMouth(mood, cx, cy, w, h)

            // Bochechinhas rosadas
            drawCircle(
                color = Color(0xFFFF8FA3).copy(alpha = 0.45f),
                radius = w * 0.045f,
                center = Offset(cx - w * 0.21f, cy + h * 0.11f)
            )
            drawCircle(
                color = Color(0xFFFF8FA3).copy(alpha = 0.45f),
                radius = w * 0.045f,
                center = Offset(cx + w * 0.21f, cy + h * 0.11f)
            )

            // Raiozinho dourado na testa no modo SPEEDING ou HAPPY
            if (mood == RaccoonMood.SPEEDING || mood == RaccoonMood.HAPPY) {
                val bolt = Path().apply {
                    moveTo(cx + w * 0.01f, cy - h * 0.24f)
                    lineTo(cx - w * 0.04f, cy - h * 0.16f)
                    lineTo(cx + w * 0.005f, cy - h * 0.16f)
                    lineTo(cx - w * 0.02f, cy - h * 0.09f)
                    lineTo(cx + w * 0.045f, cy - h * 0.18f)
                    lineTo(cx, cy - h * 0.18f)
                    close()
                }
                drawPath(bolt, Color(0xFFFBBF24))
            }
        }

        // Efeitos extras ao redor (estrelinhas brilhando, lupa, etc.)
        if (mood == RaccoonMood.CLEANING || mood == RaccoonMood.HAPPY) {
            drawOrbitSparkles(cx, cy, w * 0.41f, sparkleAngle)
        }
        if (mood == RaccoonMood.DETECTIVE) {
            drawMagnifyingGlass(cx + w * 0.27f, cy + h * 0.14f, w * 0.12f)
        }
    }
}

private fun DrawScope.drawRaccoonTail(cx: Float, cy: Float, w: Float, h: Float) {
    val tailCenter = Offset(cx + w * 0.30f, cy + h * 0.22f)
    drawOval(
        color = Color(0xFF64748B),
        topLeft = Offset(tailCenter.x - w * 0.12f, tailCenter.y - h * 0.08f),
        size = Size(w * 0.24f, h * 0.15f)
    )
    // Listrinhas do rabo
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(tailCenter.x - w * 0.02f, tailCenter.y - h * 0.06f),
        end = Offset(tailCenter.x - w * 0.02f, tailCenter.y + h * 0.05f),
        strokeWidth = w * 0.032f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(tailCenter.x + w * 0.05f, tailCenter.y - h * 0.05f),
        end = Offset(tailCenter.x + w * 0.05f, tailCenter.y + h * 0.05f),
        strokeWidth = w * 0.032f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMoodEyes(
    mood: RaccoonMood,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val leftEyeCenter = Offset(cx - w * 0.135f, cy - h * 0.025f)
    val rightEyeCenter = Offset(cx + w * 0.135f, cy - h * 0.025f)

    when (mood) {
        RaccoonMood.SLEEPY -> {
            // Olhinhos fechadinhos / sonolentos
            val stroke = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(leftEyeCenter.x - w * 0.05f, leftEyeCenter.y - h * 0.03f),
                size = Size(w * 0.10f, h * 0.06f),
                style = stroke
            )
            drawArc(
                color = Color.White,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(rightEyeCenter.x - w * 0.05f, rightEyeCenter.y - h * 0.03f),
                size = Size(w * 0.10f, h * 0.06f),
                style = stroke
            )
        }
        RaccoonMood.CLEANING -> {
            // Piscadinha feliz (^ ^)
            val stroke = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(leftEyeCenter.x - w * 0.05f, leftEyeCenter.y - h * 0.03f),
                size = Size(w * 0.10f, h * 0.07f),
                style = stroke
            )
            drawArc(
                color = Color.White,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(rightEyeCenter.x - w * 0.05f, rightEyeCenter.y - h * 0.03f),
                size = Size(w * 0.10f, h * 0.07f),
                style = stroke
            )
        }
        else -> {
            // Olhos brilhantes e expressivos
            val eyeRadius = w * 0.048f
            val pupilRadius = w * 0.026f
            drawCircle(Color.White, radius = eyeRadius, center = leftEyeCenter)
            drawCircle(Color.White, radius = eyeRadius, center = rightEyeCenter)

            val pupilOffsetX = if (mood == RaccoonMood.DETECTIVE) w * 0.012f else 0f
            drawCircle(
                Color(0xFF0F172A),
                radius = pupilRadius,
                center = Offset(leftEyeCenter.x + pupilOffsetX, leftEyeCenter.y)
            )
            drawCircle(
                Color(0xFF0F172A),
                radius = pupilRadius,
                center = Offset(rightEyeCenter.x + pupilOffsetX, rightEyeCenter.y)
            )
            // Brilhinho nos olhos
            drawCircle(
                Color.White,
                radius = w * 0.012f,
                center = Offset(leftEyeCenter.x - w * 0.015f, leftEyeCenter.y - h * 0.015f)
            )
            drawCircle(
                Color.White,
                radius = w * 0.012f,
                center = Offset(rightEyeCenter.x - w * 0.015f, rightEyeCenter.y - h * 0.015f)
            )
        }
    }
}

private fun DrawScope.drawMoodMouth(
    mood: RaccoonMood,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val stroke = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
    val mouthColor = Color(0xFF1E293B)

    when (mood) {
        RaccoonMood.SLEEPY -> {
            // Boquinha de bocejo "o"
            drawCircle(
                color = mouthColor,
                radius = w * 0.026f,
                center = Offset(cx, cy + h * 0.165f),
                style = stroke
            )
        }
        RaccoonMood.DETECTIVE -> {
            // Sorriso concentrado de lado
            drawLine(
                color = mouthColor,
                start = Offset(cx - w * 0.04f, cy + h * 0.165f),
                end = Offset(cx + w * 0.05f, cy + h * 0.155f),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round
            )
        }
        else -> {
            // Sorriso fofo em formato "w"
            drawArc(
                color = mouthColor,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.065f, cy + h * 0.12f),
                size = Size(w * 0.065f, h * 0.055f),
                style = stroke
            )
            drawArc(
                color = mouthColor,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx, cy + h * 0.12f),
                size = Size(w * 0.065f, h * 0.055f),
                style = stroke
            )
        }
    }
}

private fun DrawScope.drawOrbitSparkles(cx: Float, cy: Float, radius: Float, angleDeg: Float) {
    val angles = listOf(angleDeg, angleDeg + 120f, angleDeg + 240f)
    val colors = listOf(Color(0xFFFBBF24), Color(0xFF00B894), Color(0xFF38BDF8))
    angles.forEachIndexed { idx, deg ->
        val rad = Math.toRadians(deg.toDouble())
        val x = cx + (cos(rad) * radius).toFloat()
        val y = cy + (sin(rad) * radius).toFloat()
        drawCircle(
            color = colors[idx].copy(alpha = 0.85f),
            radius = 5.5f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawMagnifyingGlass(cx: Float, cy: Float, radius: Float) {
    drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = 0.35f),
        radius = radius,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFF0284C7),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = radius * 0.28f)
    )
    drawLine(
        color = Color(0xFF0284C7),
        start = Offset(cx + radius * 0.7f, cy + radius * 0.7f),
        end = Offset(cx + radius * 1.45f, cy + radius * 1.45f),
        strokeWidth = radius * 0.32f,
        cap = StrokeCap.Round
    )
}
