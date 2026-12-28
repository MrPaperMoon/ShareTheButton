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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.theme.contentColor

internal val ButtonTileShape = RoundedCornerShape(28.dp)

/**
 * Displays a button or a contact, including the sender of a notification.
 *
 * @param title Main text in the card.
 * @param color Card background used to choose a contrasting foreground.
 * @param modifier Modifier applied to the card.
 * @param notificationText Message shown in quotation marks below the title when nonblank.
 */
@Composable
fun ButtonTile(
    title: String,
    color: Color,
    modifier: Modifier = Modifier,
    notificationText: String? = null,
) {
    Surface(
        color = color,
        contentColor = color.contentColor,
        shape = ButtonTileShape,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(
                title,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            if (!notificationText.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.quoted_notification, notificationText),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
