package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.InternalEvent

internal sealed interface ContactInviteInternalEvent : InternalEvent {
    data class Prepared(val person: Contact, val link: String, val qr: QrImage?) : ContactInviteInternalEvent
}
