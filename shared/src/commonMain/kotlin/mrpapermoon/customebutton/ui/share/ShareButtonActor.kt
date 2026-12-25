package mrpapermoon.customebutton.ui.share

import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.PressButton
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Prepares an invitation and sends presses for the same [ButtonSelection].
 * A newly saved button supplies its own data. An existing button requires a fresh access check.
 */
@AssistedInject
class ShareButtonActor(
    private val repository: ButtonRepository,
    @Assisted private val selection: ButtonSelection?,
    private val invitation: InvitationActor,
    private val qrGenerator: QrGenerator,
    private val pressButton: PressButton,
) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        val button = selection ?: return flowOf(ShareButtonInternalEvent.MissingSelection)
        return when (event) {
            InvitationEvent.Started, InvitationEvent.Retry -> prepareLink(button)
            ShareButtonEvent.Press -> sendPress(button.id)
            else -> invitation.act(event)
        }
    }

    private fun sendPress(buttonId: String): Flow<InternalEvent> {
        return flow {
            val result = runCatchingExceptions {
                val report = pressButton(buttonId)
                if (report.failed > 0) {
                    logNonFatal { "Push service reported ${report.failed} failed deliveries" }
                    InvitationInternalEvent.ActionFailed(UiError.Server, cause = null)
                } else null
            }
            val failure = result.getOrElse { cause ->
                val uiError = cause.reportFailure { "Sending button press failed" }
                InvitationInternalEvent.ActionFailed(uiError, cause = cause)
            }
            if (failure != null) emit(failure)
            emit(ShareButtonInternalEvent.PressFinished)
        }
    }

    private fun prepareLink(selection: ButtonSelection): Flow<InternalEvent> {
        val results = flow<InternalEvent> {
            val button = when (selection) {
                is ButtonSelection.Created -> selection.button
                is ButtonSelection.Existing -> checkNotNull(repository.get(selection.id))
            }
            val link = InvitationLinks.join(button.id, button.title)
            emit(ShareButtonInternalEvent.LinkPrepared(button, link))
            val qr = qrGenerator.generate(link)
            emit(ShareButtonInternalEvent.QrPrepared(qr))
        }

        return results.catch { error ->
            val uiError = error.reportFailure { "Preparing button QR failed" }
            emit(InvitationInternalEvent.PreparationFailed(uiError))
        }
    }

    /** A restored invitation can lack a selection. In that case preparation exits without I/O. */
    @AssistedFactory
    fun interface Factory {
        fun create(selection: ButtonSelection?): ShareButtonActor
    }
}
