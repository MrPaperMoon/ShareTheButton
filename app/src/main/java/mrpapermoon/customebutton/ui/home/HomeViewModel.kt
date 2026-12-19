package mrpapermoon.customebutton.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.util.asStateAccess

/**
 * Keeps local button observation and refresh work alive for this Android ViewModel.
 *
 * The list and its pending error have separate observers. Compose can acknowledge a
 * snackbar without replacing the displayed list, and a repository update can refresh
 * the list while an error is still waiting for acknowledgement.
 */
@Inject
class HomeViewModel(actor: HomeActor) : ViewModel(), EventHandler {
    /** Latest list of locally stored buttons. */
    val viewState: StateFlow<HomeViewState>
        field = MutableStateFlow(HomeViewState())

    /** Latest list or synchronization failure awaiting acknowledgement. */
    val error: StateFlow<UiError?>
        field = MutableStateFlow<UiError?>(null)

    private val reducer = HomeEventReducer(viewState.asStateAccess(), error.asStateAccess(), actor, viewModelScope)

    init {
        onEvent(HomeEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
