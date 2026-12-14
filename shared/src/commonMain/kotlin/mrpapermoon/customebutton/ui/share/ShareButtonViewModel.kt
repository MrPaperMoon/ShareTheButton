package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.PressButton
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

/** Builds the local invitation and renders its QR code. */
@AssistedInject
class ShareButtonViewModel(
    private val repository: ButtonRepository,
    @Assisted private val buttonId: String,
    private val shareInvitation: ShareInvitationUseCase,
    private val clipboard: ClipboardRepository,
    private val qrGenerator: QrGenerator,
    private val pressButton: PressButton,
) : ViewModel(), EventHandler {
    /** Invitation content and feedback for the latest user action. */
    val viewState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    init {
        viewModelScope.launch { prepareLink() }
    }

    override fun onEvent(event: Event) {
        require(event is InvitationEvent || event is ShareButtonEvent)
        dispatch(event)
    }

    private fun dispatch(event: Event) {
        val previous = viewState.value
        val next = previous.reduce(event)
        viewState.value = next
        when (event) {
            ShareButtonEvent.Press -> if (next != previous) {
                viewModelScope.launch { sendPress() }
            }
            InvitationEvent.Retry -> if (next != previous) {
                viewModelScope.launch { prepareLink() }
            }
            InvitationEvent.OnCopyClick -> next.linkState.link?.let { link ->
                runCatchingExceptions { clipboard.copy(link) }
                    .onSuccess { dispatch(LinkCopied) }
                    .onFailure { dispatch(ActionFailed(it.reportFailure("Copying invitation failed"))) }
            }
            InvitationEvent.OnShareClick -> next.linkState.link?.let { link ->
                viewModelScope.launch {
                    runCatchingExceptions { shareInvitation(link) }
                        .onFailure { dispatch(ActionFailed(it.reportFailure("Sharing invitation failed"))) }
                }
            }
        }
    }

    private suspend fun sendPress() {
        try {
            runCatchingExceptions {
                val report = pressButton(buttonId)
                if (report.failed > 0) {
                    logNonFatal { "Push service reported ${report.failed} failed deliveries" }
                    dispatch(ActionFailed(UiError.Server))
                }
            }.onFailure { error ->
                dispatch(ActionFailed(error.reportFailure("Sending button press failed")))
            }
        } finally {
            dispatch(PressFinished)
        }
    }

    private suspend fun prepareLink() {
        runCatchingExceptions {
            val button = checkNotNull(repository.get(buttonId)).toButton()
            val link = InvitationLinks.join(button.id, button.title)
            dispatch(LinkPrepared(button, link))
            dispatch(QrPrepared(qrGenerator.generate(link)))
        }.onFailure { error ->
            dispatch(PreparationFailed(error.reportFailure("Preparing button QR failed")))
        }
    }

    /** Metro assisted factory for a model with a navigation-supplied button ID. */
    @AssistedFactory
    fun interface Factory {
        /** Creates the screen model for the given [buttonId]. */
        fun create(buttonId: String): ShareButtonViewModel
    }
}

private data class LinkPrepared(val button: SharedButton, val link: String) : Event
private data class QrPrepared(val qr: QrImage) : Event
private data class PreparationFailed(val error: UiError) : Event
private data class ActionFailed(val error: UiError) : Event
private data object LinkCopied : Event
private data object PressFinished : Event

private fun ShareButtonViewState.reduce(event: Event): ShareButtonViewState = when (event) {
    ShareButtonEvent.Press -> if (canPress) copy(isSending = true) else this
    PressFinished -> copy(isSending = false)
    is LinkPrepared -> copy(button = event.button, linkState = InvitationLinkState.Ready(event.link))
    is QrPrepared -> copy(qr = event.qr)
    is PreparationFailed -> copy(
        linkState = InvitationLinkState.Failed,
        effect = InvitationEffect.Failure(event.error),
    )
    is ActionFailed -> copy(effect = InvitationEffect.Failure(event.error))
    InvitationEvent.Retry -> if (linkState == InvitationLinkState.Failed) {
        copy(linkState = InvitationLinkState.Loading, effect = null)
    } else this
    LinkCopied -> copy(effect = InvitationEffect.OnCopyLink)
    InvitationEvent.MessageShown -> copy(effect = null)
    else -> this
}
