package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.ButtonContent
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.ButtonTileShape
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListContentPadding
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
fun HomeScreenContent(state: State<HomeViewState>, modifier: Modifier = Modifier) {
    val navigationDispatcher = LocalNavigationEventHandler.current

    val buttons = state.value.buttons
    if (buttons.isEmpty()) {
        BoxWithConstraints(modifier) {
            // Leave room for a wrapping hint above the action that creates the first button.
            val illustrationLimit = maxHeight / 3
            EmptyListContent(
                title = R.string.empty_title,
                description = R.string.empty_description,
            ) {
                RoundedButton(
                    text = stringResource(R.string.heart_mark),
                    textColor = ButtonContent,
                    modifier = Modifier.sizeIn(maxWidth = illustrationLimit, maxHeight = illustrationLimit),
                )
            }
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
                        .clickable {
                            navigationDispatcher.onNavigationEvent(
                                NavigationEvent.NavigateTo(Screen.Share(button.id))
                            )
                        },
                    subtitle = button.actionText,
                )
            }
        }
    }
}
