package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.Event

/**
 * @property button Preview of the selected button.
 * @property linkState Availability of the invitation.
 * @property qr Generated code, if available.
 * @property effect Pending snackbar feedback.
 * @property isSending Whether a press is in flight.
 */
data class ShareButtonViewState(
    val button: SharedButton = SharedButton.stub(),
    val linkState: InvitationLinkState = InvitationLinkState.Loading,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
    val isSending: Boolean = false,
) {
    /** A ready button accepts one press at a time. */
    val canPress: Boolean
        get() = linkState is InvitationLinkState.Ready && !isSending
}

sealed interface ShareButtonEvent : Event {
    data object Press : ShareButtonEvent
}
