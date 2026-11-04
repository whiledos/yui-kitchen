package com.kitchen.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Хвилястий індикатор прогресу (у дусі Material 3 Expressive).
 * Використовується лише в режимі приготування, щоб не перевантажувати інтерфейс.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 8.dp,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 30.dp,
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "wavePhase",
    )
    Canvas(modifier.fillMaxWidth().height(amplitude * 2 + strokeWidth + 4.dp)) {
        val stroke = strokeWidth.toPx()
        val amp = amplitude.toPx()
        val wl = wavelength.toPx()
        val centerY = size.height / 2f
        val start = stroke / 2f
        val end = size.width - stroke / 2f
        val progressX = (start + (end - start) * progress.coerceIn(0f, 1f))

        // Трек — рівна лінія після поточного прогресу.
        if (progressX < end) {
            drawLine(trackColor, Offset(progressX, centerY), Offset(end, centerY), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        // Пройдене — хвиля.
        val path = Path()
        var x = start
        path.moveTo(x, centerY + amp * sin((2 * PI * x / wl).toFloat() - phase))
        while (x < progressX) {
            x = (x + 3f).coerceAtMost(progressX)
            path.lineTo(x, centerY + amp * sin((2 * PI * x / wl).toFloat() - phase))
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
