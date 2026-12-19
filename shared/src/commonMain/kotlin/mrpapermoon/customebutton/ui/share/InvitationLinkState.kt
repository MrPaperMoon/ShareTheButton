package mrpapermoon.customebutton.ui.share

sealed class InvitationLinkState {
    /** URI to copy or share in [Ready], or `null` in [Loading] and [Failed]. */
    open val link: String? = null

    data object Loading : InvitationLinkState()
    data object Failed : InvitationLinkState()
    data class Ready(override val link: String) : InvitationLinkState()
}
