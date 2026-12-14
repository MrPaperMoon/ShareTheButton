package mrpapermoon.customebutton.ui.home

import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.UiError

sealed class HomeEvent : Event {
    internal data class Failed(val error: UiError) : HomeEvent()
    data object ErrorShown : HomeEvent()
    /** @property buttonId Button targeted by the action. */
    data class OnAppBarActionClick(val buttonId: String) : HomeEvent()
}
