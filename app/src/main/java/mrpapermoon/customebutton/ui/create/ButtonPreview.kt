package mrpapermoon.customebutton.ui.create

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.RoundedButton

/** Renders the reviewed values without handlers for pressing, sharing or posting a notification. */
@Composable
internal fun ButtonPreview(draft: ButtonUiState) {
    val color = Color(draft.color)
    val title = draft.title.ifEmpty { "—" }
    val label = draft.actionText.ifEmpty { "—" }
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        PreviewSection(R.string.creator_button_preview) {
            RoundedButton(text = label, containerColor = color)
        }
        PreviewSection(R.string.creator_list_preview) {
            ButtonTile(title = title, subtitle = label, color = color)
        }
        PreviewSection(R.string.creator_notification_preview) {
            NotificationPreview(title = title, message = draft.notificationText.ifEmpty { "—" })
        }
    }
}

@Composable
private fun PreviewSection(@StringRes label: Int, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.align(Alignment.Start).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun NotificationPreview(title: String, message: String) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.notification_24),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(36.dp).background(colors.primary, CircleShape).padding(8.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.creator_notification_header, stringResource(R.string.app_name)),
                    style = typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(text = title, style = typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(text = message, style = typography.bodyMedium)
            }
        }
    }
}
