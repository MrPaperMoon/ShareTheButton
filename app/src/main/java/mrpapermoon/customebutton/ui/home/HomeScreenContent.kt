package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.theme.ButtonContent
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.ButtonTileShape
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListContentPadding
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
internal fun HomeScreenContent(
    state: State<HomeViewState>,
    onShareButton: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttons = state.value.buttons
    if (buttons.isEmpty()) {
        EmptyListContent(
            title = R.string.empty_title,
            modifier = modifier,
            description = R.string.empty_description,
        ) {
            RoundedButton(stringResource(R.string.heart_mark), textColor = ButtonContent)
        }
    } else {
        LazyColumn(
            modifier = modifier.padding(horizontal = 8.dp),
            contentPadding = ListContentPadding,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                buttons,
                key = { it.id }
            ) { button ->
                ButtonTile(
                    title = button.title,
                    color = Color(button.color),
                    modifier = Modifier
                        .clip(ButtonTileShape)
                        .clickable { onShareButton(button.id) },
                    notificationText = button.notificationText,
                )
            }
        }
    }
}
