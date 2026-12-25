package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.ui.Event

/** Loading starts with the signed-in tabs. Only a user action requests a refresh. */
sealed interface ContactListEvent : Event {
    /** Subscribe once for this list and load the first snapshot. */
    data object Started : ContactListEvent

    /** Pull down on the list or explicitly retry a failed request. */
    data object Refresh : ContactListEvent
}
