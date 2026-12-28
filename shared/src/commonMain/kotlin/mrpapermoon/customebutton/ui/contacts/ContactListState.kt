package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.repository.Contact

/** The current user's contact list and its request status. */
sealed interface ContactListState {
    /** The initial request has not started yet. */
    data object Initial : ContactListState

    /** A request is in progress with no list to display. */
    data object Loading : ContactListState

    /**
     * @property people The last successful result, including an empty list.
     * @property isRefreshing Whether a new request is running while [people] remains visible.
     */
    data class Ready(val people: List<Contact>, val isRefreshing: Boolean = false) : ContactListState

    /** No request has succeeded yet. A failed refresh of an existing list keeps [Ready]. */
    data object Failed : ContactListState
}
