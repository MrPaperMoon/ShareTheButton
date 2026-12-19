package mrpapermoon.customebutton.ui.contacts

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/**
 * A platform resume and a manual refresh can overlap. Mark the request in the same
 * snapshot that drives the progress indicator before starting the actor.
 */
class ContactListEventReducer(
    state: StateAccess<ContactListState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ContactListState>(state, actor, scope) {
    override fun reduce(event: Event) {
        if (event !is ContactListEvent) return

        val accepted = state.updateIf({ it.canLoad(event) }) { current ->
            when (current) {
                is ContactListState.Ready -> current.copy(isRefreshing = true)
                else -> ContactListState.Loading
            }
        }
        if (accepted) act(event)
    }

    private fun ContactListState.canLoad(event: ContactListEvent): Boolean {
        return when (this) {
            ContactListState.Initial -> event == ContactListEvent.Started
            ContactListState.Loading -> false
            is ContactListState.Ready -> !isRefreshing && event != ContactListEvent.Retry
            is ContactListState.Failed -> true
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        state.update { current ->
            when (result) {
                is ContactListInternalEvent.Loaded -> ContactListState.Ready(result.people)
                is ContactListInternalEvent.Failed -> ContactListState.Failed(result.error)
                else -> current
            }
        }
    }
}
