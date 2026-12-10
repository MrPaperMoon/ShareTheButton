package mrpapermoon.customebutton.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.ui.theme.contentColor

/**
 * Displays a card in a button or contact list.
 *
 * @param title Main text in the card.
 * @param color Card background used to choose a contrasting foreground.
 * @param subtitle Secondary text below the title.
 * @param modifier Modifier applied to the card.
 */
@Composable
fun ButtonTile(
    title: String,
    color: Color,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        color = color,
        contentColor = color.contentColor,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
