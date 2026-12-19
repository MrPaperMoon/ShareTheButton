package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Copies [link] through the platform clipboard and maps the outcome to shared invitation feedback.
 *
 * The caller supplies the UI thread when the clipboard implementation requires it.
 * This synchronous helper runs on the caller's dispatcher.
 */
internal fun ClipboardRepository.copyInvitationLink(link: String): InvitationInternalEvent {
    val result = runCatchingExceptions { copy(link) }
    val failure = result.exceptionOrNull() ?: return InvitationInternalEvent.LinkCopied

    val uiError = failure.reportFailure { "Copying invitation failed" }
    return InvitationInternalEvent.ActionFailed(uiError, cause = failure)
}
