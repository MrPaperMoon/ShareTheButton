package mrpapermoon.customebutton.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.TileList
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ContactListScreen(viewModel: ContactListViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(ContactListEvent.Started)
    }
    val navigation = LocalNavigationEventHandler.current
    ContactListScreen(state, viewModel) {
        navigation.onNavigationEvent(NavigationEvent.NavigateTo(Screen.ContactInvite))
    }
}

@Composable
private fun ContactListScreen(
    state: ContactListState,
    eventHandler: EventHandler,
    onInvite: () -> Unit,
) {
    ListScaffold(
        title = R.string.my_people,
        subtitle = R.string.people_tagline,
        actionLabel = R.string.share_contact,
        onAdd = onInvite,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state is ContactListState.Ready && state.isRefreshing,
            onRefresh = { eventHandler.onEvent(ContactListEvent.Refresh) },
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                ContactListState.Initial, ContactListState.Loading -> CircularProgressIndicator()
                is ContactListState.Failed -> EmptyListContent(
                    title = state.error.messageResource(),
                    action = {
                        TextButton(onClick = { eventHandler.onEvent(ContactListEvent.Retry) }) {
                            Text(stringResource(R.string.retry))
                        }
                    },
                )
                is ContactListState.Ready -> ContactList(state.people)
            }
        }
    }
}

@Composable
private fun ContactList(people: List<Contact>) {
    if (people.isEmpty()) {
        EmptyListContent(title = R.string.people_empty) {
            Icon(
                painterResource(R.drawable.emoji_people_24),
                contentDescription = null,
                modifier = Modifier.size(144.dp).background(ContactColor, CircleShape).padding(44.dp),
                tint = ContactColor.contentColor,
            )
        }
    } else {
        TileList {
            items(people, key = { it.userId }) { person ->
                ButtonTile(title = person.name, color = ContactColor)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ContactsPreview() {
    STBTheme {
        ContactListScreen(ContactListState.Ready(emptyList()), EventHandler, onInvite = {})
    }
}
