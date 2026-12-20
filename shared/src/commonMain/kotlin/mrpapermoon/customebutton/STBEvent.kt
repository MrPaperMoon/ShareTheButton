package mrpapermoon.customebutton

import mrpapermoon.customebutton.ui.Event

/** Platform events for the shared session, invitations and notification taps. */
sealed interface STBEvent : Event {
    data object Started : STBEvent
    data class NotificationOpened(val payload: String) : STBEvent
    data class SenderShown(val pressId: String) : STBEvent
}
