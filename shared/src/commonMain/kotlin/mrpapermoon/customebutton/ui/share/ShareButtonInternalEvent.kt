package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.InternalEvent

internal sealed interface ShareButtonInternalEvent : InternalEvent {
    data object MissingSelection : ShareButtonInternalEvent
    data object PressSent : ShareButtonInternalEvent
    data object PressFinished : ShareButtonInternalEvent
    data class LinkPrepared(val button: SharedButton, val link: String) : ShareButtonInternalEvent
    data class QrPrepared(val qr: QrImage) : ShareButtonInternalEvent
}
