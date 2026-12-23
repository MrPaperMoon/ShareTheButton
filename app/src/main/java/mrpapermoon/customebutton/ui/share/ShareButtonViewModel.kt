package mrpapermoon.customebutton.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/**
 * Retains the selected button's invitation across recompositions. Each Android back-stack
 * entry owns its actor and cancels outstanding requests when the entry is removed.
 */
class ShareButtonViewModel(actor: ShareButtonActor) : ViewModel(), EventHandler {
    /** Button preview, invitation and progress of the current press. */
    val viewState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    private val reducer = ShareButtonEventReducer(viewState.asStateAccess(), actor, viewModelScope)

    /** Acknowledged sends for this screen, consumed once by its snackbar host. */
    internal val pressConfirmations = reducer.pressConfirmations

    init {
        onEvent(InvitationEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
