package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage

/**
 * Button preview, invitation and press status for the sharing screen.
 *
 * @property button Preview of the selected button, initially a placeholder.
 * @property linkState Availability of the link for copying and sharing.
 * @property qr QR code for the link. This can still be `null` in [InvitationLinkState.Ready].
 * @property effect Feedback awaiting [InvitationEvent.MessageShown] or a request to close the invitation.
 * @property isSending Whether a button press is in progress.
 */
data class ShareButtonViewState(
    val button: SharedButton = SharedButton.stub(),
    val linkState: InvitationLinkState = InvitationLinkState.Initial,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
    val isSending: Boolean = false,
) {
    /** Whether the link is ready and the previous press has finished. */
    val canPress: Boolean
        get() = linkState is InvitationLinkState.Ready && !isSending
}
