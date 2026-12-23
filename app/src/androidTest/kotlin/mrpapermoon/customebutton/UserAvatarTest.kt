package mrpapermoon.customebutton

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.widget.UserAvatar
import mrpapermoon.customebutton.widget.profileSymbols
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class UserAvatarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun visibleContentIsCenteredInTheCircleAcrossFontFallbacks() {
        val label = mutableStateOf("A")
        val diameter = mutableStateOf(168.dp)
        compose.setContent {
            Box(Modifier.background(Color.White)) {
                UserAvatar(Avatar(-1, -16777216, label.value), diameter.value)
            }
        }
        val errors = mutableListOf<String>()
        val cases = listOf(
            "A", "КМ", "Камал", "😊", "🐱", "🧑🏽‍🚀", "abcdefgh12345678", "♥️", "☕", "🌿Hi", "A♥", "✌🏽",
        ) + profileSymbols
        val sizes = listOf(168.dp, 132.dp, 116.dp, 108.dp, 80.dp)
        for ((index, text) in cases.withIndex()) {
            compose.runOnIdle {
                label.value = text
                diameter.value = sizes[index % sizes.size]
            }
            val image = compose.onNodeWithText(text).captureToImage().toPixelMap()
            var hasColor = false
            var left = image.width
            var top = image.height
            var right = -1
            var bottom = -1
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    val pixel = image[x, y]
                    if (pixel.alpha > 0.5f && minOf(pixel.red, pixel.green, pixel.blue) < 0.9f) {
                        if (maxOf(pixel.red, pixel.green, pixel.blue) - minOf(pixel.red, pixel.green, pixel.blue) > 0.1f) {
                            hasColor = true
                        }
                        left = minOf(left, x)
                        right = maxOf(right, x)
                        top = minOf(top, y)
                        bottom = maxOf(bottom, y)
                    }
                }
            }
            if ((text in profileSymbols || text == "A♥") && hasColor) errors += "$text ignored the selected foreground"
            if (text in listOf("🐱", "♥️", "☕", "✌🏽") && !hasColor) errors += "$text lost its emoji color"
            val dx = (left + right + 1 - image.width) / 2f
            val dy = (top + bottom + 1 - image.height) / 2f
            if (right < left || bottom < top || maxOf(abs(dx), abs(dy)) > image.width * 0.012f) {
                errors += "$text at ${image.width}px offset ($dx, $dy)"
            }
        }
        assertTrue(errors.joinToString(), errors.isEmpty())
    }
}
