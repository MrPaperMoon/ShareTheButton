package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface ContactListInternalEvent : InternalEvent {
    data object Loading : ContactListInternalEvent
    data class Loaded(val people: List<Contact>) : ContactListInternalEvent
    data class Failed(val error: UiError) : ContactListInternalEvent
}
