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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.navigation.ContactsRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.EmptyListContent
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.TileList
import mrpapermoon.customebutton.widget.messageResource

/** Reuses the preloaded list. Pull and retry request [ContactListEvent.Refresh] only on this tab. */
@Composable
internal fun ContactListScreen(
    viewModel: ContactListViewModel,
    navigation: Navigator,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    ContactListScreen(
        state = state,
        onRefresh = {
            // Pull-to-refresh can finish a cancelled drag after Back has already changed tabs.
            if (navigation.isCurrent) viewModel.onEvent(ContactListEvent.Refresh)
        },
        onInvite = { navigation.open(ContactsRoute.Invite) },
        modifier = modifier,
    )
}

@Composable
private fun ContactListScreen(
    state: ContactListState,
    onRefresh: () -> Unit,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListScaffold(
        title = R.string.my_people,
        subtitle = R.string.people_tagline,
        actionLabel = R.string.share_contact,
        onAdd = onInvite,
        modifier = modifier,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state is ContactListState.Ready && state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                ContactListState.Initial, ContactListState.Loading -> CircularProgressIndicator()
                is ContactListState.Failed -> EmptyListContent(
                    title = state.error.messageResource(),
                    titleModifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    action = {
                        TextButton(onClick = onRefresh) {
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
        ContactListScreen(ContactListState.Ready(emptyList()), onRefresh = {}, onInvite = {})
    }
}
