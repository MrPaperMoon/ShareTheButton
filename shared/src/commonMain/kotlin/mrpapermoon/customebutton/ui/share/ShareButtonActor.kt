package mrpapermoon.customebutton.ui.share

import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.entity.SharedButton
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
 * Prepares the invitation and sends presses for the [buttonId] in the route.
 * Only a matching [published] response can supply the first invitation without a fresh lookup.
 */
@AssistedInject
class ShareButtonActor(
    private val repository: ButtonRepository,
    @Assisted private val buttonId: String,
    @Assisted private val published: SharedButton?,
    private val invitation: InvitationActor,
    private val qrGenerator: QrGenerator,
    private val pressButton: PressButton,
) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        return when (event) {
            InvitationEvent.Started, InvitationEvent.Retry -> prepareLink()
            ShareButtonEvent.Press -> sendPress()
            else -> invitation.act(event)
        }
    }

    private fun sendPress(): Flow<InternalEvent> {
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

    private fun prepareLink(): Flow<InternalEvent> {
        val results = flow<InternalEvent> {
            if (buttonId.isBlank()) {
                logNonFatal { "Missing button ID when preparing invitation" }
                emit(ShareButtonInternalEvent.MissingSelection)
                return@flow
            }

            val button = published?.takeIf { it.id == buttonId } ?: checkNotNull(repository.get(buttonId))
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

    /** Creates an actor for a single visit. Only the editor supplies a confirmed PUT response. */
    @AssistedFactory
    fun interface Factory {
        fun create(buttonId: String, published: SharedButton?): ShareButtonActor
    }
}
