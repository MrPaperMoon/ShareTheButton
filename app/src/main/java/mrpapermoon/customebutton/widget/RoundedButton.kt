package mrpapermoon.customebutton.widget

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import mrpapermoon.customebutton.ui.theme.contentColor

/** Displays the same label in the review and the invitation. Only the caller can make it clickable. */
@Composable
internal fun RoundedButton(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFF4A7C1),
    textColor: Color = containerColor.contentColor,
    shape: Shape = CircleShape,
) {
    val diameter = 144.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    Surface(
        modifier = modifier.size(diameter),
        color = containerColor,
        contentColor = textColor,
        shape = shape,
    ) {
        BoxWithConstraints(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 1.15.em,
            )
            // Keep short labels on one line. Wrap long names before shrinking them further.
            val width = rememberTextMeasurer().measure(text, style.copy(fontSize = 14.sp)).size.width
            val singleLine = width <= constraints.maxWidth
            Text(
                text = text,
                textAlign = TextAlign.Center,
                style = style,
                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = if (singleLine) 52.sp else 22.sp,
                    stepSize = 1.sp,
                ),
            )
        }
    }
}
