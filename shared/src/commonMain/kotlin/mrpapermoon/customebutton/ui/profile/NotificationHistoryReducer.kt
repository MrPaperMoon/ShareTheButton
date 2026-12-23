package mrpapermoon.customebutton.ui.profile

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.entity.NotificationPage
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess
import mrpapermoon.customebutton.ui.UiError

enum class HistoryEvent : Event { Refresh, More }

data class HistoryFailure(val operation: HistoryEvent, val error: UiError)

data class HistoryState(
    val page: NotificationPage? = null,
    val loading: HistoryEvent? = null,
    val failure: HistoryFailure? = null,
)

/** Profile edits and history requests have independent progress, errors and lifetimes. */
class NotificationHistoryReducer(
    private val accountId: String,
    state: StateAccess<HistoryState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<HistoryState>(state, actor, scope) {
    override fun reduce(event: Event) {
        if (event !is HistoryEvent || state().loading != null) return
        val before = when (event) {
            HistoryEvent.Refresh -> null
            HistoryEvent.More -> state().page?.nextBefore ?: return
        }
        state.update { it.copy(loading = event, failure = null) }
        act(HistoryRequest(accountId, before))
    }

    override fun onResult(request: Event, result: InternalEvent) {
        state.update { current ->
            val operation = current.loading ?: return@update current
            when (result) {
                is HistoryLoaded -> HistoryState(page = current.merge(result.page))
                is HistoryFailed -> current.copy(loading = null, failure = HistoryFailure(operation, result.error))
                else -> current
            }
        }
    }

    private fun HistoryState.merge(incoming: NotificationPage): NotificationPage {
        val loaded = page ?: return incoming
        if (loading == HistoryEvent.More) return incoming.copy(items = loaded.items + incoming.items)
        // Keep already loaded older pages on resume only if the refreshed page reaches them.
        val boundary = incoming.nextBefore ?: return incoming
        val overlap = loaded.items.indexOfFirst { it.id == boundary }
        if (overlap < 0) return incoming
        return loaded.copy(items = incoming.items + loaded.items.drop(overlap + 1))
    }
}
