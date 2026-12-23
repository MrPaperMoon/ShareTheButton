package mrpapermoon.customebutton.ui.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.share.InvitationScreen
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
internal fun ShareContactScreen(viewModel: ContactInviteViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val navigation = LocalNavigationEventHandler.current
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = state.effect,
        eventHandler = viewModel,
        title = R.string.share_contact,
        onBack = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) },
        message = R.string.contact_invite_message,
        qrLabel = R.string.contact_qr,
    ) {
        state.person?.let { RoundedButton(text = it.name, containerColor = ContactColor) }
    }
}
