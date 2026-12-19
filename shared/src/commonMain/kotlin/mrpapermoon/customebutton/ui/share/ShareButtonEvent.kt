package mrpapermoon.customebutton.ui.share

import mrpapermoon.customebutton.ui.Event

sealed interface ShareButtonEvent : Event {
    data object Press : ShareButtonEvent
}
