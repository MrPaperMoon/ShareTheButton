package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.UiError

sealed class InvitationLinkState {
    /** Available only while the invitation can be shared. */
    open val link: String? = null

    data object Loading : InvitationLinkState()
    data object Failed : InvitationLinkState()
    data class Ready(override val link: String) : InvitationLinkState()
}

sealed interface InvitationEvent : Event {
    data object Retry : InvitationEvent
    data object OnShareClick : InvitationEvent
    data object OnCopyClick : InvitationEvent
    data object MessageShown : InvitationEvent
}

sealed interface InvitationEffect {
    /** @property error User-facing failure category for the last action. */
    class Failure(val error: UiError) : InvitationEffect
    data object OnCopyLink : InvitationEffect
}
