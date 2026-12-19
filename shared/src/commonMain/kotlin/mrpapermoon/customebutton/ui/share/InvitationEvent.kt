package mrpapermoon.customebutton.ui.share

/** User actions on the invitation displayed by a contact or button screen. */
sealed interface InvitationEvent : ContactInviteEvent, ShareButtonEvent {
    data object Started : InvitationEvent
    data object Retry : InvitationEvent
    data object MessageShown : InvitationEvent

    /** Captures the [link] displayed at the time of the click. */
    sealed interface LinkAction : InvitationEvent {
        val link: String
    }

    data class OnShareClick(override val link: String) : LinkAction
    data class OnCopyClick(override val link: String) : LinkAction
}
