package mrpapermoon.customebutton.ui.contacts

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/** The first appearance reuses the preload. Later appearances refresh remote changes. */
class ContactListEventReducer(
    state: StateAccess<ContactListState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<ContactListState>(state, actor, scope) {
    private var hasBeenShown = false

    override fun reduce(event: Event) {
        when (event) {
            ContactListEvent.Started -> {
                val started = state.updateIf({ it == ContactListState.Initial }) { ContactListState.Loading }
                if (started) act(event)
            }
            ContactListEvent.Shown -> {
                if (hasBeenShown) refresh()
                hasBeenShown = true
            }
            ContactListEvent.Refresh -> refresh()
            ContactListEvent.Retry -> if (state() is ContactListState.Failed) refresh()
        }
    }

    private fun refresh() {
        val accepted = state.updateIf({ it.canRefresh }) { it.loading() }
        if (accepted) act(ContactListEvent.Refresh)
    }

    private val ContactListState.canRefresh: Boolean
        get() = when (this) {
            is ContactListState.Ready -> !isRefreshing
            is ContactListState.Failed -> true
            ContactListState.Initial, ContactListState.Loading -> false
        }

    private fun ContactListState.loading(): ContactListState = when (this) {
        is ContactListState.Ready -> copy(isRefreshing = true)
        else -> ContactListState.Loading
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
}
