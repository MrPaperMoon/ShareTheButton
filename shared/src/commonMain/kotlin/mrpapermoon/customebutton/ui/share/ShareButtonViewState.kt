package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.entity.SharedButton

/** Local button preview, invitation URI and its QR image. */
data class ShareButtonViewState(
    val button: SharedButton = SharedButton.stub(),
    val linkState: InvitationLinkState = InvitationLinkState.Loading,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
)

