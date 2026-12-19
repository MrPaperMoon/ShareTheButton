package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface InvitationInternalEvent : InternalEvent {
    data object LinkCopied : InvitationInternalEvent
    data class PreparationFailed(val error: UiError) : InvitationInternalEvent

    /**
     * Preserves the original [cause] until the reducer handles the result.
     * Only [error] belongs in observable UI state. A delivery report can indicate
     * failed pushes without an underlying exception.
     */
    class ActionFailed(val error: UiError, val cause: Throwable?) : InvitationInternalEvent
}
