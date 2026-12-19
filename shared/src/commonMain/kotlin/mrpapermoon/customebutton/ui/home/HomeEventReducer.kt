package mrpapermoon.customebutton.ui.home

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.UiError

/** Keeps the latest list visible on failure and the error pending until [HomeEvent.ErrorShown]. */
class HomeEventReducer(
    state: StateAccess<HomeViewState>,
    private val error: StateAccess<UiError?>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<HomeViewState>(state, actor, scope) {
    override fun reduce(event: Event) {
        when (event) {
            HomeEvent.Started -> act(event)
            HomeEvent.ErrorShown -> error.update { null }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (result) {
            is HomeInternalEvent.Loaded -> state.update { HomeViewState(result.buttons) }
            is HomeInternalEvent.Failed -> error.update { result.error }
        }
    }
}
