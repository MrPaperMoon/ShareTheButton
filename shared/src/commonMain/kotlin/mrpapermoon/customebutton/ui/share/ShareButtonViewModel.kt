package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.stickToEvent
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase

/** Builds the local invitation and renders its QR code. */
@AssistedInject
class ShareButtonViewModel(
    private val repository: ButtonRepository,
    @Assisted private val buttonId: String,
    private val shareInvitation: ShareInvitationUseCase,
    private val clipboard: ClipboardRepository,
    private val qrGenerator: QrGenerator,
) : ViewModel(), EventHandler {
    val viewState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    init {
        viewModelScope.launch { prepareLink() }
    }

    override fun onEvent(event: Event) {
        stickToEvent<InvitationEvent>(event)
        super.onEvent(event)
        when (event) {
            is InvitationEvent.OnCopyClick -> {
                clipboard.copy(event.link)
                viewState.update { it.copy(effect = InvitationEffect.OnCopyLink) }
            }

            is InvitationEvent.OnShareClick -> {
                viewModelScope.launch { shareInvitation(event.link) }
            }

            InvitationEvent.Retry -> {
                viewModelScope.launch { prepareLink() }
            }
        }
    }

    private suspend fun prepareLink() {
        try {
            val button = requireNotNull(repository.get(buttonId)).toButton()
            val link = invitationLink("join", button.id, button.title)
            viewState.update { it.copy(button = button, linkState = InvitationLinkState.Ready(link)) }
            val qr = qrGenerator.generate(link)
            viewState.update { it.copy(qr = qr) }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            logNonFatal(error) { "Could not prepare button QR" }
            viewState.update { it.copy(linkState = InvitationLinkState.Failed) }
        }
    }

    /** Metro assisted factory for a model with a navigation-supplied button ID. */
    @AssistedFactory
    fun interface Factory {
        /** Creates the screen model for the given [buttonId]. */
        fun create(buttonId: String): ShareButtonViewModel
    }
}
