package mrpapermoon.customebutton.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.util.asStateAccess

/** Starts loading contacts with the signed-in tabs, before the list enters composition. */
@Inject
class ContactListViewModel(actor: ContactListActor) : ViewModel(), EventHandler {
    /** Latest contact list or loading status displayed by Compose. */
    val viewState: StateFlow<ContactListState>
        field = MutableStateFlow<ContactListState>(ContactListState.Initial)

    /** Pending failure, independent of the last successfully loaded contacts. */
    val error: StateFlow<UiError?>
        field = MutableStateFlow<UiError?>(null)

    private val reducer = ContactListEventReducer(viewState.asStateAccess(), error.asStateAccess(), actor, viewModelScope)

    init {
        onEvent(ContactListEvent.Started)
    }

    override fun onEvent(event: Event) = reducer(event)
}
