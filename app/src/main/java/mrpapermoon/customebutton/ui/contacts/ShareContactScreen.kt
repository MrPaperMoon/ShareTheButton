package mrpapermoon.customebutton.ui.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.share.InvitationScreen
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
internal fun ShareContactScreen(viewModel: ContactInviteViewModel, onBack: () -> Unit) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = state.effect,
        eventHandler = viewModel,
        onBack = onBack,
        title = R.string.share_contact,
        shareLabel = R.string.share_contact,
        message = R.string.contact_invite_message,
        qrLabel = R.string.contact_qr,
    ) {
        state.person?.let { RoundedButton(text = it.name, containerColor = ContactColor) }
    }
}
