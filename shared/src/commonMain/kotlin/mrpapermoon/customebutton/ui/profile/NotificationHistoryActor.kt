package mrpapermoon.customebutton.ui.profile

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.entity.NotificationPage
import mrpapermoon.customebutton.repository.NotificationHistoryRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

internal data class HistoryRequest(val accountId: String, val before: Long?) : Event
internal data class HistoryLoaded(val page: NotificationPage) : InternalEvent
internal data class HistoryFailed(val error: UiError) : InternalEvent

@Inject
class NotificationHistoryActor(private val repository: NotificationHistoryRepository) : Actor {
    override fun act(event: Event): Flow<InternalEvent> = flow {
        if (event !is HistoryRequest) return@flow
        val result = runCatchingExceptions { repository.load(event.accountId, event.before) }
        emit(result.fold(::HistoryLoaded) { HistoryFailed(it.reportFailure { "Loading notifications failed" }) })
    }
}
