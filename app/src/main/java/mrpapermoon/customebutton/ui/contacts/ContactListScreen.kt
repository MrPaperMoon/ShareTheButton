package mrpapermoon.customebutton.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.navigation.ContactsRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListContentPadding
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ContactListScreen(
    viewModel: ContactListViewModel,
    navigation: Navigator,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // A back gesture can preview the list without ever resuming it.
    LaunchedEffect(lifecycle, viewModel) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            lifecycle.withResumed { viewModel.onEvent(ContactListEvent.Shown) }
        }
    }
    ContactListScreen(
        state = state,
        eventHandler = viewModel,
        onInvite = { navigation.open(ContactsRoute.Invite) },
        modifier = modifier,
    )
}

@Composable
private fun ContactListScreen(
    state: ContactListState,
    eventHandler: EventHandler,
    onInvite: () -> Unit,
    modifier: Modifier,
) {
    ListScaffold(
        title = R.string.my_people,
        subtitle = R.string.people_tagline,
        actionLabel = R.string.share_contact,
        onAdd = onInvite,
        modifier = modifier,
        snackbarHost = {
            val failure = state as? ContactListState.Failed
            ScreenSnackbarHost(failure?.error?.messageResource())
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state is ContactListState.Ready && state.isRefreshing,
            onRefresh = { eventHandler.onEvent(ContactListEvent.Refresh) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                ContactListState.Initial, ContactListState.Loading -> CircularProgressIndicator()
                is ContactListState.Failed -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TextButton(onClick = { eventHandler.onEvent(ContactListEvent.Retry) }) {
                        Text(stringResource(R.string.retry))
                    }
                }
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
                modifier = Modifier
                    .size(144.dp)
                    .background(ContactColor, CircleShape)
                    .padding(44.dp),
                tint = ContactColor.contentColor,
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentPadding = ListContentPadding,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(people, key = { it.userId }) { person ->
                ButtonTile(title = person.name, color = ContactColor)
            }
        }
    }
}
