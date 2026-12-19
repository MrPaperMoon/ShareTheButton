package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.UiError

/**
 * Keeps feedback in the screen snapshot until the native UI sends [InvitationEvent.MessageShown].
 *
 * A result can arrive while a screen has no active observer. The next observer can still
 * display the pending message using the platform's own presentation mechanism.
 */
sealed interface InvitationEffect {
    /** A distinct occurrence of [error], even when consecutive failures have the same category. */
    class Failure(val error: UiError) : InvitationEffect

    /** Confirms that the invitation link was copied to the clipboard. */
    data object OnCopyLink : InvitationEffect
}
