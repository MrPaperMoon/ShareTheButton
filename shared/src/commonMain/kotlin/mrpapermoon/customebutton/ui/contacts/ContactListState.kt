package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.UiError

/** The current user's contact list and its request status. */
sealed interface ContactListState {
    /** The platform has created the screen but has not yet reported its first appearance. */
    data object Initial : ContactListState

    /** A request is in progress with no list to display. */
    data object Loading : ContactListState

    /**
     * @property people The last successful result, including an empty list.
     * @property isRefreshing Whether a new request is running while [people] remains visible.
     */
    data class Ready(val people: List<Contact>, val isRefreshing: Boolean = false) : ContactListState

    /** The list is unavailable due to [error]. The UI can send [ContactListEvent.Retry]. */
    data class Failed(val error: UiError) : ContactListState
}
