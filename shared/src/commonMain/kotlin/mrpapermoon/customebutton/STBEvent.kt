package mrpapermoon.customebutton

import mrpapermoon.customebutton.ui.Event

/** Platform events for the shared session, invitations and notification taps. */
sealed interface STBEvent : Event {
    data object Started : STBEvent

    /** A tap from the private notification entry point, still subject to recipient checks. */
    data class NotificationOpened(val payload: String) : STBEvent

    /** Acknowledge only the press actually opened by the platform. */
    data class NotificationHandled(val pressId: String) : STBEvent
}
