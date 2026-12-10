package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.Event

sealed class InvitationLinkState {
    open val link: String? = null

    data object Loading : InvitationLinkState()
    data object Failed : InvitationLinkState()
    data class Ready(override val link: String) : InvitationLinkState()
}

sealed interface InvitationEvent : Event {
    data object Retry : InvitationEvent
    data class OnShareClick(val link: String) : InvitationEvent
    data class OnCopyClick(val link: String) : InvitationEvent
}

sealed interface InvitationEffect {
    data object OnCopyLink : InvitationEffect
}
