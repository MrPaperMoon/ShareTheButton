package mrpapermoon.customebutton.ui.home

import mrpapermoon.customebutton.ui.Event

sealed interface HomeEvent : Event {
    data object Started : HomeEvent
    data object ErrorShown : HomeEvent
    data class OnAppBarActionClick(val buttonId: String) : HomeEvent
}
