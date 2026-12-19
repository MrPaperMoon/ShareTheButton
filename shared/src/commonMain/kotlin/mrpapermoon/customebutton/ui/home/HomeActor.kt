package mrpapermoon.customebutton.ui.home

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.util.runCatchingExceptions

/** Refresh and observation run concurrently under the same platform-owned collection. */
@Inject
class HomeActor(private val repository: ButtonRepository) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        if (event != HomeEvent.Started) return emptyFlow()
        val updates = channelFlow<InternalEvent> {
            launch {
                val result = runCatchingExceptions { repository.load() }
                result.onFailure { failure ->
                    val error = failure.reportFailure { "Button sync failed" }
                    send(HomeInternalEvent.Failed(error))
                }
            }
            repository.buttons
                .catch { failure ->
                    val error = failure.reportFailure { "Reading buttons failed" }
                    send(HomeInternalEvent.Failed(error))
                }
                .collect { send(HomeInternalEvent.Loaded(it)) }
        }
        return updates.buffer(0)
    }
}
