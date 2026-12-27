package mrpapermoon.customebutton.ui.share

sealed class InvitationLinkState {
    /** URI to copy or share in [Ready], or `null` while the link is unavailable. */
    open val link: String? = null

    /** The screen has not requested preparation yet. */
    data object Initial : InvitationLinkState()
    data object Loading : InvitationLinkState()
    data object Failed : InvitationLinkState()
    data class Ready(override val link: String) : InvitationLinkState()
}
