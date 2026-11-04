package com.kitchen.app.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Анімований борщ (вид зверху) для заставки:
 * інгредієнти з'являються по черзі, сметана «плюхається» в тарілку, юшка повільно кружляє, над тарілкою йде пара.
 */
@Composable
fun AnimatedBorscht(modifier: Modifier = Modifier) {
    val soup = remember { Animatable(0f) }
    val strips = remember { Animatable(0f) }
    val cream = remember { Animatable(0f) }
    val dill = remember { Animatable(0f) }
    val bun = remember { Animatable(0f) }
    val garlic = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { soup.animateTo(1f, tween(500)) }
        launch { delay(200); strips.animateTo(1f, tween(600)) }
        launch { delay(450); cream.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
        launch { delay(700); dill.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
        launch { delay(650); bun.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
        launch { delay(850); garlic.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
    }

    val loop = rememberInfiniteTransition(label = "borscht")
    val spin = loop.animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "spin")
    val steam = loop.animateFloat(0f, 1f, infiniteRepeatable(tween(2_200, easing = LinearEasing)), label = "steam")
    val shadow = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)

    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.80f
        val c = center + Offset(-r * 0.08f, -r * 0.02f)
        fun at(x: Float, y: Float) = c + Offset(r * x, r * y)

        // Тарілка
        drawCircle(shadow, radius = r, center = at(0f, 0.06f))
        drawCircle(Color.White, radius = r, center = c)
        drawCircle(Color(0xFFF1E9EC), radius = r * 0.84f, center = c)

        // Юшка «наливається» від центру
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFC0263F), Color(0xFF9A1632), Color(0xFF6E0E26)),
                center = at(-0.1f, -0.1f),
                radius = r * 0.78f,
            ),
            radius = r * 0.74f * soup.value,
            center = c,
        )

        // Усе, що плаває, повільно кружляє разом із юшкою
        rotate(spin.value, pivot = c) {
            val a = strips.value
            listOf(-0.42f to 0.18f, 0.30f to 0.40f, -0.18f to -0.46f, 0.48f to -0.10f, -0.05f to 0.52f, -0.52f to -0.12f)
                .forEachIndexed { i, (x, y) ->
                    drawCircle(
                        Color(0xFFF08A4B),
                        radius = r * (0.028f + (i % 3) * 0.012f) * a,
                        center = at(x, y),
                        alpha = 0.35f * a,
                    )
                }
            val pieces = listOf(
                Triple(-0.45f to -0.25f, 35f, Color(0xFF4F0A1E)),
                Triple(-0.30f to 0.35f, -20f, Color(0xFF4F0A1E)),
                Triple(0.38f to 0.22f, 70f, Color(0xFF4F0A1E)),
                Triple(0.10f to -0.50f, 10f, Color(0xFF4F0A1E)),
                Triple(-0.55f to 0.05f, 80f, Color(0xFFE07A2E)),
                Triple(0.25f to 0.48f, 25f, Color(0xFFE07A2E)),
                Triple(-0.10f to 0.40f, 60f, Color(0xFFF2D7A6)),
                Triple(0.50f to -0.28f, -35f, Color(0xFFF2D7A6)),
                Triple(-0.38f to -0.48f, -60f, Color(0xFFF2D7A6)),
            )
            pieces.forEachIndexed { i, (pos, angle, color) ->
                // кожна соломинка з'являється трохи пізніше за попередню
                val local = ((a * pieces.size) - i).coerceIn(0f, 1f)
                if (local > 0f) {
                    val p = at(pos.first, pos.second)
                    rotate(angle, pivot = p) {
                        drawLine(
                            color,
                            start = p + Offset(-r * 0.09f * local, 0f),
                            end = p + Offset(r * 0.09f * local, 0f),
                            strokeWidth = r * 0.04f,
                            cap = StrokeCap.Round,
                            alpha = 0.9f * local,
                        )
                    }
                }
            }
        }

        // Сметана: «плюхається» з пружинкою, спіраль крутиться повільніше за юшку
        val creamCenter = at(0.10f, -0.06f)
        if (cream.value > 0f) {
            scale(cream.value, pivot = creamCenter) {
                drawCircle(Color(0x33000000), radius = r * 0.23f, center = creamCenter + Offset(r * 0.02f, r * 0.03f))
                drawCircle(Color(0xFFFFFAF5), radius = r * 0.23f, center = creamCenter)
                rotate(-spin.value * 1.6f, pivot = creamCenter) {
                    val spiral = Path()
                    for (i in 0..60) {
                        val t = i / 60f
                        val angle = t * 4.2f * PI.toFloat()
                        val rr = r * 0.17f * t
                        val x = creamCenter.x + rr * cos(angle)
                        val y = creamCenter.y + rr * sin(angle)
                        if (i == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
                    }
                    drawPath(spiral, Color(0xFFE9DCD2), style = Stroke(width = r * 0.025f, cap = StrokeCap.Round))
                }
            }
        }

        // Кріп падає зверху
        val dillColor = Color(0xFF3F7D3A)
        if (dill.value > 0f) {
            listOf(Triple(0.22f to -0.24f, -30f, 1f), Triple(-0.04f to 0.10f, 50f, 0.85f), Triple(0.30f to 0.06f, 110f, 0.7f))
                .forEach { (pos, angle, k) ->
                    val p = at(pos.first, pos.second) + Offset(0f, -r * 0.35f * (1f - dill.value))
                    rotate(angle + (1f - dill.value) * 90f, pivot = p) {
                        val len = r * 0.16f * k
                        drawLine(dillColor, p, p + Offset(len, 0f), strokeWidth = r * 0.014f, cap = StrokeCap.Round, alpha = dill.value.coerceIn(0f, 1f))
                        for (j in 1..4) {
                            val base = p + Offset(len * j / 5f, 0f)
                            val leaf = r * 0.05f * k
                            drawLine(dillColor, base, base + Offset(leaf * 0.5f, -leaf), strokeWidth = r * 0.01f, cap = StrokeCap.Round, alpha = dill.value.coerceIn(0f, 1f))
                            drawLine(dillColor, base, base + Offset(leaf * 0.5f, leaf), strokeWidth = r * 0.01f, cap = StrokeCap.Round, alpha = dill.value.coerceIn(0f, 1f))
                        }
                    }
                }
        }

        // Пара: три хвилясті цівки піднімаються й тануть
        for (k in 0 until 3) {
            val phase = (steam.value + k / 3f) % 1f
            val alpha = sin(phase * PI.toFloat()) * 0.38f * soup.value
            if (alpha <= 0.01f) continue
            val x0 = c.x + r * (-0.28f + 0.28f * k)
            val yBottom = c.y - r * 0.05f - phase * r * 0.75f
            val path = Path()
            val length = r * 0.5f
            for (i in 0..24) {
                val t = i / 24f
                val y = yBottom - t * length
                val x = x0 + sin((t * 2f + phase * 2f + k) * PI.toFloat()) * r * 0.06f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Color.White, alpha = alpha, style = Stroke(width = r * 0.06f, cap = StrokeCap.Round))
        }

        // Пампушка під'їжджає справа
        if (bun.value > 0f) {
            val b = at(0.82f, 0.80f) + Offset(r * 0.6f * (1f - bun.value), 0f)
            scale(0.6f + 0.4f * bun.value, pivot = b) {
                drawCircle(shadow, radius = r * 0.27f, center = b + Offset(0f, r * 0.04f))
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFF0B455), Color(0xFFD38A2A), Color(0xFFA9661B)),
                        center = b + Offset(-r * 0.08f, -r * 0.08f),
                        radius = r * 0.32f,
                    ),
                    radius = r * 0.27f,
                    center = b,
                )
                drawOval(Color(0x55FFFFFF), topLeft = b + Offset(-r * 0.17f, -r * 0.19f), size = Size(r * 0.18f, r * 0.10f))
                listOf(-0.08f to 0.02f, 0.06f to -0.06f, 0.09f to 0.09f, -0.04f to 0.12f).forEachIndexed { i, (x, y) ->
                    drawCircle(
                        if (i % 2 == 0) Color(0xFFFFF6E0) else Color(0xFF4E8A3E),
                        radius = r * 0.025f,
                        center = b + Offset(r * x, r * y),
                    )
                }
            }
        }

        // Зубчик часнику «перекочується» зліва
        if (garlic.value > 0f) {
            val g = at(-0.98f, 0.82f) + Offset(-r * 0.4f * (1f - garlic.value), 0f)
            rotate(-25f - 120f * (1f - garlic.value), pivot = g) {
                drawOval(Color(0xFFF7F0E2), topLeft = g + Offset(-r * 0.09f, -r * 0.13f), size = Size(r * 0.18f, r * 0.26f))
                drawLine(Color(0xFFE2D5BC), g + Offset(0f, -r * 0.10f), g + Offset(0f, r * 0.10f), strokeWidth = r * 0.012f, cap = StrokeCap.Round)
            }
        }
    }
}
