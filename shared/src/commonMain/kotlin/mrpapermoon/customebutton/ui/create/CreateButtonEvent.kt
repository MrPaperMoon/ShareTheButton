package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.Event

/** Step changes and actions on the creation wizard. */
sealed interface CreateButtonEvent : Event {
    data class SelectStep(val step: CreateButtonStep) : CreateButtonEvent
    data object Next : CreateButtonEvent
    data object Previous : CreateButtonEvent
    data object Save : CreateButtonEvent
    data object DismissError : CreateButtonEvent
}
