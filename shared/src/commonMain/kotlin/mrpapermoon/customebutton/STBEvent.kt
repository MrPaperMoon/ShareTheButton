package mrpapermoon.customebutton

import mrpapermoon.customebutton.ui.Event

/** Platform events for the shared session and incoming invitations. */
sealed interface STBEvent : Event {
    data object Started : STBEvent
}
