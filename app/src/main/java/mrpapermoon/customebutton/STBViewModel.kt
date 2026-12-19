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
 * The activity owns the session and invitation collections across destination changes.
 * Replacing the incoming intent only cancels the previous link collection.
 */
@Inject
class STBViewModel(actor: STBActor) : ViewModel(), EventHandler {
    /** Session status and the latest invitation feedback shared across screens. */
    val viewState: StateFlow<STBState>
        field = MutableStateFlow(STBState())

    private val reducer = STBEventReducer(viewState.asStateAccess(), actor, viewModelScope)

    init {
        onEvent(STBEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
