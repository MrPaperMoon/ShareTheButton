package mrpapermoon.customebutton.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.home.ListAppBar
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.share.InvitationScreen
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

private val ContactColor = Color(0xFF9DE0C3)

@Composable
fun ContactListScreen(viewModel: ContactListViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    ContactListScreen(state, viewModel)
}

@Composable
private fun ContactListScreen(state: ContactListState, eventHandler: EventHandler) {
    val nav = LocalNavigationEventHandler.current
    Scaffold(
        snackbarHost = {
            val failure = state as? ContactListState.Failed
            ScreenSnackbarHost(failure?.error?.messageResource())
        },
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        topBar = {
            ListAppBar(
                title = R.string.my_people,
                subtitle = R.string.people_tagline,
                back = {
                    IconButton(onClick = { nav.onNavigationEvent(NavigationEvent.PopBackStack) }) {
                        Icon(painterResource(R.drawable.baseline_chevron_left_24), stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.background,
                onClick = { nav.onNavigationEvent(NavigationEvent.NavigateTo(Screen.ContactInvite)) },
            ) {
                Icon(painterResource(R.drawable.emoji_people_24), stringResource(R.string.share_contact))
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (val current = state) {
                ContactListState.Loading -> CircularProgressIndicator()
                is ContactListState.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(onClick = { eventHandler.onEvent(ContactListEvent.Retry) }) {
                        Text(stringResource(R.string.retry))
                    }
                }
                is ContactListState.Ready -> ContactList(current.people)
            }
        }
    }
}

@Composable
private fun ContactList(people: List<Contact>) {
    if (people.isEmpty()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Icon(
                painterResource(R.drawable.emoji_people_24),
                contentDescription = null,
                modifier = Modifier.size(144.dp).background(ContactColor, CircleShape).padding(44.dp),
                tint = ContactColor.contentColor,
            )
            Text(stringResource(R.string.people_empty), style = MaterialTheme.typography.titleLarge)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(people, key = { it.userId }) { person ->
                ButtonTile(title = person.name, color = ContactColor)
            }
        }
    }
}

@Composable
fun ShareContactScreen(viewModel: ContactInviteViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = state.effect,
        eventHandler = viewModel,
        title = R.string.share_contact,
        shareLabel = R.string.share_contact,
        message = R.string.contact_invite_message,
        qrLabel = R.string.contact_qr,
    ) {
        state.person?.let { RoundedButton(text = it.name, containerColor = ContactColor) }
    }
}
