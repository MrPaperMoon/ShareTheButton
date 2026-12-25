package mrpapermoon.customebutton.ui.contacts

import mrpapermoon.customebutton.ui.Event

sealed interface ContactListEvent : Event {
    data object Started : ContactListEvent
    data object Shown : ContactListEvent
    data object Refresh : ContactListEvent
    data object Retry : ContactListEvent
}
