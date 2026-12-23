package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.Event

/** User actions on the review page. Android owns the navigation stack. */
sealed interface CreateButtonEvent : Event {
    /** Submit the reviewed draft once, unless a previous request is still in progress or succeeded. */
    data object Save : CreateButtonEvent

    /** Acknowledge the currently displayed error. */
    data object DismissError : CreateButtonEvent
}
