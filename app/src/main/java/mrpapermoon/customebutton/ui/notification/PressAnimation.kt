package mrpapermoon.customebutton.ui.notification

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.ui.theme.ContactColor
import kotlin.math.PI
import kotlin.math.sin

/** A single burst along the sides leaves the contact name and message readable. */
@Composable
internal fun PressAnimation(icon: ButtonIcon, accent: Color, modifier: Modifier, progress: () -> Float) {
    val colors = listOf(accent, MaterialTheme.colorScheme.primary, ContactColor, MaterialTheme.colorScheme.tertiary)
    val heart = remember(icon) {
        if (icon != ButtonIcon.Heart) return@remember null
        Path().apply {
            moveTo(0f, 0.9f)
            cubicTo(-2.2f, -0.5f, -0.5f, -1.5f, 0f, -0.45f)
            cubicTo(0.5f, -1.5f, 2.2f, -0.5f, 0f, 0.9f)
            close()
        }
    }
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
                val shape = if (heart != null && i % 3 == 0) heart else star
                drawPath(shape, colors[i % colors.size], alpha = 0.9f)
            }
        }
    }
}
