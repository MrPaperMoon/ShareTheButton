package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.entity.SharedButton

/** Local button preview, invitation URI and its QR image. */
data class ShareButtonViewState(
    val button: SharedButton = SharedButton.stub(),
    val linkState: LinkState = LinkState.Loading,
    val qr: QrImage? = null,
    val effect: ShareButtonEffect? = null,
) {
    sealed class LinkState {
        open val link: String? = null

        data object Loading : LinkState()
        data object Failed : LinkState()
        data class Ready(override val link: String) : LinkState()
    }
}

