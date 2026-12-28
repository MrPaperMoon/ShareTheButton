package mrpapermoon.customebutton

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/**
 * The activity keeps observing the session while it handles invitations and notification taps.
 * Each new invitation supersedes the last one independently of any pending notification.
 */
@Inject
class STBViewModel(actor: STBActor) : ViewModel(), EventHandler {
    /** Session, invitation feedback and the most recent tap awaiting navigation. */
    val viewState: StateFlow<STBState>
        field = MutableStateFlow(STBState())

    private val reducer = STBEventReducer(viewState.asStateAccess(), actor, viewModelScope)

    init {
        onEvent(STBEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
