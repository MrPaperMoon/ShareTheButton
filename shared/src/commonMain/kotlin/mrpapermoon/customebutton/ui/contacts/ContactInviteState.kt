package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationLinkState

/**
 * The current user's invitation to connect as a contact.
 *
 * @property person Profile to preview once the invitation is ready.
 * @property linkState Availability of the link for copying and sharing.
 * @property qr QR code for the same link, or `null` until preparation succeeds.
 * @property effect Feedback awaiting acknowledgement by the UI.
 */
data class ContactInviteState(
    val person: Contact? = null,
    val linkState: InvitationLinkState = InvitationLinkState.Loading,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
)
