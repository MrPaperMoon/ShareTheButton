package mrpapermoon.customebutton.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/**
 * Retains the list across Android navigation. The destination forwards lifecycle events
 * independently of how many collectors observe [viewState].
 */
@Inject
class ContactListViewModel(actor: ContactListActor) : ViewModel(), EventHandler {
    /** Latest contact list or loading status displayed by Compose. */
    val viewState: StateFlow<ContactListState>
        field = MutableStateFlow<ContactListState>(ContactListState.Initial)

    private val reducer = ContactListEventReducer(viewState.asStateAccess(), actor, viewModelScope)

    override fun onEvent(event: Event) = reducer(event)
}
