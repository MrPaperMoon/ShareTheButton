package mrpapermoon.customebutton.ui.home

import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError

internal sealed interface HomeInternalEvent : InternalEvent {
    data class Loaded(val buttons: List<SharedButton>) : HomeInternalEvent
    data class Failed(val error: UiError) : HomeInternalEvent
}
