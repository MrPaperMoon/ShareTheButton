package mrpapermoon.customebutton.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.navigation.ContactsRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.TileList
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ContactListScreen(
    viewModel: ContactListViewModel,
    navigation: Navigator,
    modifier: Modifier = Modifier,
) {
    ContactListScreen(
        state = viewModel.viewState.collectAsStateWithLifecycle(),
        error = viewModel.error.collectAsStateWithLifecycle(),
        eventHandler = viewModel,
        onInvite = { navigation.open(ContactsRoute.Invite) },
        modifier = modifier,
    )
}

@Composable
private fun ContactListScreen(
    state: State<ContactListState>,
    error: State<UiError?>,
    eventHandler: EventHandler,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onRefresh = dropUnlessResumed { eventHandler.onEvent(ContactListEvent.Refresh) }
    ListScaffold(
        title = R.string.my_people,
        subtitle = R.string.people_tagline,
        actionLabel = R.string.share_contact,
        onAdd = onInvite,
        modifier = modifier,
        snackbarHost = {
            ScreenSnackbarHost(error.value?.messageResource()) {
                eventHandler.onEvent(ContactListEvent.ErrorShown)
            }
        },
    ) { padding ->
        val viewState = state.value
        PullToRefreshBox(
            isRefreshing = viewState is ContactListState.Ready && viewState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (viewState) {
                ContactListState.Initial, ContactListState.Loading -> CircularProgressIndicator()
                ContactListState.Failed -> Box(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(onClick = onRefresh) {
                        Text(stringResource(R.string.retry))
                    }
                }
                is ContactListState.Ready -> ContactList(viewState.people)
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
                modifier = Modifier
                    .size(144.dp)
                    .background(ContactColor, CircleShape)
                    .padding(44.dp),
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
        ContactListScreen(
            state = rememberUpdatedState(ContactListState.Ready(emptyList())),
            error = rememberUpdatedState(null),
            eventHandler = EventHandler,
            onInvite = {},
        )
    }
}
