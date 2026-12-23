package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage

/**
 * Button preview, invitation and press status for the sharing screen.
 *
 * @property button Selected button, or null until its data has been loaded.
 * @property linkState Availability of the link for copying and sharing.
 * @property qr QR code for the link. This can still be `null` in [InvitationLinkState.Ready].
 * @property effect Feedback awaiting [InvitationEvent.MessageShown].
 * @property isSending Whether a button press is in progress.
 */
data class ShareButtonViewState(
    val button: SharedButton? = null,
    val linkState: InvitationLinkState = InvitationLinkState.Loading,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
    val isSending: Boolean = false,
) {
    /** Whether the selected button and its link are ready and the previous press has finished. */
    val canPress: Boolean
        get() = button != null && linkState is InvitationLinkState.Ready && !isSending
}
