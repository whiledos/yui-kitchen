package com.kitchen.app.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/** Compose-обгортка над RoundedPolygon: полігон масштабується під розмір елемента. */
class PolygonShape(private val polygon: RoundedPolygon) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bounds = polygon.calculateBounds()
        val width = bounds[2] - bounds[0]
        val height = bounds[3] - bounds[1]
        val matrix = android.graphics.Matrix().apply {
            postTranslate(-bounds[0], -bounds[1])
            postScale(size.width / width, size.height / height)
        }
        val path = polygon.toPath().apply { transform(matrix) }
        return Outline.Generic(path.asComposePath())
    }
}

/** М'яка «печивинка» — виразна форма для аватарів і ілюстрацій (Material 3 Expressive). */
val CookieShape: Shape = PolygonShape(
    RoundedPolygon.star(
        numVerticesPerRadius = 9,
        innerRadius = 0.86f,
        rounding = CornerRounding(radius = 0.32f),
        innerRounding = CornerRounding(radius = 0.32f),
    ),
)

/** Ширша хвиляста форма для великих плям на онбордингу. */
val BloomShape: Shape = PolygonShape(
    RoundedPolygon.star(
        numVerticesPerRadius = 12,
        innerRadius = 0.9f,
        rounding = CornerRounding(radius = 0.25f),
        innerRounding = CornerRounding(radius = 0.25f),
    ),
)
