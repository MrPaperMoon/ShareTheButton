package mrpapermoon.customebutton

import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.navigation.NavigationEvent

/** Platform events for the shared session, invitations and notification taps. */
sealed interface STBEvent : Event {
    data object Started : STBEvent
    data class NotificationOpened(val payload: String) : STBEvent
    data class NavigationHandled(val navigation: NavigationEvent) : STBEvent
}
