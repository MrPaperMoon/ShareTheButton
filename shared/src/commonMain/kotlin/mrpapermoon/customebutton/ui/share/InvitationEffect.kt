package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.UiError

/** Feedback remains pending until [InvitationEvent.MessageShown] or the screen leaves. */
sealed interface InvitationEffect {
    /** Leave an invitation with a missing or blank button ID. */
    data object Close : InvitationEffect

    /** A distinct occurrence of [error], even when consecutive failures have the same category. */
    class Failure(val error: UiError) : InvitationEffect

    /** Confirms that the invitation link was copied to the clipboard. */
    data object OnCopyLink : InvitationEffect

    /** One confirmation for a press with at least one accepted push and no failures. */
    class PressSent : InvitationEffect
}
