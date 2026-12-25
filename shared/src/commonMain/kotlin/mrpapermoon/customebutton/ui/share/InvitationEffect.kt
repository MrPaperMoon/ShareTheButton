package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.UiError

/** Feedback remains pending until [InvitationEvent.MessageShown] or the screen leaves. */
sealed interface InvitationEffect {
    /** Leave an invitation that cannot be restored because its selection is missing. */
    data object Close : InvitationEffect

    /** A distinct occurrence of [error], even when consecutive failures have the same category. */
    class Failure(val error: UiError) : InvitationEffect

    /** Confirms that the invitation link was copied to the clipboard. */
    data object OnCopyLink : InvitationEffect
}
