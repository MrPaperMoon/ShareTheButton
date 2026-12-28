package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.ui.Event

/** User actions and initial loading for the contact list. */
sealed interface ContactListEvent : Event {
    /** Subscribe once for this list and load the first snapshot. */
    data object Started : ContactListEvent

    /** Pull down on the list or explicitly retry a failed request. */
    data object Refresh : ContactListEvent

    /** The snackbar closed. Returning to the tab should not show the same failure again. */
    data object ErrorShown : ContactListEvent
}
