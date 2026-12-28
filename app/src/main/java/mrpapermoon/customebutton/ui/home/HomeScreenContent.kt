package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.TileList

/** Shows the notification below each title, including for older buttons with a separate action label. */
@Composable
internal fun HomeScreenContent(
    buttons: List<SharedButton>,
    onShareButton: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (buttons.isEmpty()) {
        EmptyListContent(
            title = R.string.empty_title,
            modifier = modifier,
            description = R.string.empty_description,
        ) {
            RoundedButton(stringResource(R.string.heart_mark))
        }
    } else {
        TileList(modifier) {
            items(buttons, key = { it.id }) { button ->
                ButtonTile(
                    title = button.title,
                    color = Color(button.color),
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraLarge)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.share_button),
                            onClick = { onShareButton(button.id) },
                        ),
                    notificationText = button.notificationText,
                )
            }
        }
    }
}
