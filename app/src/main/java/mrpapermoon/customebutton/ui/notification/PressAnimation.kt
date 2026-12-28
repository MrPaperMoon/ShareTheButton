package mrpapermoon.customebutton.ui.notification

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.ui.theme.ContactColor
import kotlin.math.PI
import kotlin.math.sin

/** Drawn before the opaque message card so the burst never obscures either line of text. */
@Composable
internal fun PressAnimation(accent: Color, modifier: Modifier, progress: () -> Float) {
    val colors = listOf(accent, MaterialTheme.colorScheme.primary, ContactColor, MaterialTheme.colorScheme.tertiary)
    val star = remember {
        Path().apply {
            moveTo(0f, -1f)
            quadraticTo(0.14f, -0.1f, 0.8f, 0f)
            quadraticTo(0.14f, 0.1f, 0f, 1f)
            quadraticTo(-0.14f, 0.1f, -0.8f, 0f)
            quadraticTo(-0.14f, -0.1f, 0f, -1f)
            close()
        }
    }
    Canvas(modifier) {
        val elapsed = progress()
        if (elapsed >= 1f) return@Canvas
        val height = size.height.coerceAtMost(760.dp.toPx())
        repeat(24) { i ->
            val t = (elapsed - (i * 7 % 11) * 0.028f) / 0.72f
            if (t <= 0f || t >= 1f) return@repeat
            val side = if (i % 2 == 0) 1 else -1
            val drift = 0.24f + (i * 5 % 7) * 0.037f
            val lift = 1.05f + (i * 3 % 8) * 0.095f
            val x = center.x + side * size.width * (0.18f + (drift - 0.18f) * (2f * t - t * t))
            val y = center.y + height * (0.23f - lift * t + 0.84f * t * t)
            val radius = (8 + i % 5 * 2).dp.toPx() * sin(PI * t).toFloat()
            withTransform({
                translate(x, y)
                rotate(side * (t * 70f - 35f), Offset.Zero)
                scale(radius, radius, Offset.Zero)
            }) {
                drawPath(star, colors[i % colors.size], alpha = 0.9f)
            }
        }
    }
}

/** Briefly scales the card into place and draws the rays outside its bounds. */
internal fun Modifier.arrivalPulse(
    accent: Color,
    foreground: Color,
    progress: () -> Float,
): Modifier = graphicsLayer {
    val release = LinearOutSlowInEasing.transform((progress() * 4f).coerceAtMost(1f))
    scaleX = 0.94f + 0.06f * release
    scaleY = scaleX
}.drawWithCache {
    val ink = lerp(accent, foreground, 0.2f)
    val stroke = 3.dp.toPx()
    val spread = minOf(size.width * 0.3f, 140.dp.toPx())
    val travel = 64.dp.toPx()
    val gap = 8.dp.toPx()
    onDrawWithContent {
        drawContent()
        val fraction = progress()
        if (fraction <= 0f || fraction >= 1f) return@onDrawWithContent

        val pulse = sin(fraction * PI).toFloat()
        for (index in -2..2) {
            val x = center.x + spread * index / 2f
            val distance = gap + travel * fraction * if (index % 2 == 0) 1f else 0.68f
            val ray = Offset((x - center.x) * 0.1f, 12.dp.toPx()) * pulse
            val top = Offset(x, -distance)
            val bottom = Offset(x, size.height + distance)
            drawLine(ink, top, top + Offset(ray.x, -ray.y), stroke, StrokeCap.Round, alpha = pulse)
            drawLine(ink, bottom, bottom + ray, stroke, StrokeCap.Round, alpha = pulse)
        }
    }
}
