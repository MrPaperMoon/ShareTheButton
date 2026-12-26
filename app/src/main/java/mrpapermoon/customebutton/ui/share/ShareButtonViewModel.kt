package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/** Starts preparation once per invitation entry. A rotation keeps the same request and QR code. */
class ShareButtonViewModel(actor: ShareButtonActor) : ViewModel(), EventHandler {
    /** Preview, link, QR code and press status. */
    val viewState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    /** Feedback to acknowledge or a request to close an invalid invitation. */
    val effect: StateFlow<InvitationEffect?>
        field = MutableStateFlow<InvitationEffect?>(null)

    private val reducer = ShareButtonEventReducer(
        viewState.asStateAccess(),
        effect.asStateAccess(),
        actor,
        viewModelScope,
    )

    init {
        onEvent(InvitationEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
