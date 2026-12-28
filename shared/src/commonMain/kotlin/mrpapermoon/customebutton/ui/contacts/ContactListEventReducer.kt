package mrpapermoon.customebutton.ui.contacts

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.UiError

/** Reuses the preload across tab changes and accepts one manual refresh at a time. */
class ContactListEventReducer(
    state: StateAccess<ContactListState>,
    private val error: StateAccess<UiError?>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ContactListState>(state, actor, scope) {
    override fun reduce(event: Event) {
        if (event !is ContactListEvent) return

        when (event) {
            ContactListEvent.ErrorShown -> error.update { null }
            ContactListEvent.Started, ContactListEvent.Refresh -> {
                val accepted = state.updateIf({ it.canLoad(event) }) { it.loading() }
                if (accepted) act(event)
            }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        when (result) {
            ContactListInternalEvent.Loading -> {
                error.update { null }
                state.update { it.loading() }
            }
            is ContactListInternalEvent.Loaded -> state.update { ContactListState.Ready(result.people) }
            is ContactListInternalEvent.Failed -> {
                state.update { current ->
                    if (current is ContactListState.Ready) {
                        current.copy(isRefreshing = false)
                    } else {
                        ContactListState.Failed
                    }
                }
                error.update { result.error }
            }
        }
    }

    private fun ContactListState.canLoad(event: ContactListEvent): Boolean = when (this) {
        ContactListState.Initial -> event == ContactListEvent.Started
        ContactListState.Loading -> false
        is ContactListState.Ready -> !isRefreshing && event == ContactListEvent.Refresh
        ContactListState.Failed -> event == ContactListEvent.Refresh
    }

    private fun ContactListState.loading(): ContactListState = when (this) {
        is ContactListState.Ready -> copy(isRefreshing = true)
        else -> ContactListState.Loading
    }
}
