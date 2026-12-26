package mrpapermoon.customebutton.ui.contacts

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/** Reuses the preload across tab changes and accepts one manual refresh at a time. */
class ContactListEventReducer(
    state: StateAccess<ContactListState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ContactListState>(state, actor, scope) {
    override fun reduce(event: Event) {
        if (event !is ContactListEvent) return

        val accepted = state.updateIf({ it.canLoad(event) }) { it.loading() }
        if (accepted) act(event)
    }

    override fun onResult(request: Event, result: InternalEvent) {
        state.update { current ->
            when (result) {
                ContactListInternalEvent.Loading -> current.loading()
                is ContactListInternalEvent.Loaded -> ContactListState.Ready(result.people)
                is ContactListInternalEvent.Failed -> ContactListState.Failed(result.error)
                else -> current
            }
        }
    }

    private fun ContactListState.canLoad(event: ContactListEvent): Boolean = when (this) {
        ContactListState.Initial -> event == ContactListEvent.Started
        ContactListState.Loading -> false
        is ContactListState.Ready -> !isRefreshing && event == ContactListEvent.Refresh
        is ContactListState.Failed -> event == ContactListEvent.Refresh
    }

    private fun ContactListState.loading(): ContactListState = when (this) {
        is ContactListState.Ready -> copy(isRefreshing = true)
        else -> ContactListState.Loading
    }
}
