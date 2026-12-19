package mrpapermoon.customebutton.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.logging.logBreadcrumb
import mrpapermoon.customebutton.util.getAvailableProcessors

/**
 * Serializes screen input and actor results in the scope of the native ViewModel.
 *
 * A screen can remain on the back stack, so the queue is bounded according to the
 * number of processors available to the platform.
 * Input is admitted before [reduce] can change [state]. Actor results wait for space
 * so a completed request cannot leave the screen stuck in a loading state.
 */
abstract class EventReducer<S>(
    protected val state: StateAccess<S>,
    private val actor: Actor,
    private val scope: CoroutineScope,
) {
    private val events = Channel<() -> Unit>(capacity = eventQueueCapacity)

    init {
        scope.launch {
            for (handle in events) handle()
        }.invokeOnCompletion { events.cancel() }
    }

    /** Enqueues [event] without suspending the platform UI thread. */
    operator fun invoke(event: Event) {
        val result = events.trySend { reduce(event) }
        if (result.isFailure) logRejected(event, if (result.isClosed) "closed" else "full")
    }

    /** Handles [event] locally and calls [act] only when the screen needs actor work. */
    protected abstract fun reduce(event: Event)

    /** Starts a separate collection so a long-lived flow leaves the queue free for input. */
    protected fun act(event: Event) {
        scope.launch { collectResults(event) }
    }

    /** Collects within the caller's lifetime so a newer intent can cancel a previous collection. */
    protected suspend fun collectResults(request: Event) {
        actor.act(request).collect { result ->
            try {
                events.send { onResult(request, result) }
            } catch (cancelled: CancellationException) {
                logRejected(result, "cancelled")
                throw cancelled
            }
        }
    }

    /** Applies one [result] from [request] to the latest screen state. */
    protected abstract fun onResult(request: Event, result: InternalEvent)

    private fun logRejected(event: Any, reason: String) {
        logBreadcrumb { "${this::class.simpleName} rejected ${event::class.simpleName} (queue $reason)" }
    }

    private companion object {
        /** Maximum number of pending transitions per screen. */
        val eventQueueCapacity = (getAvailableProcessors() * 2) * 12
    }
}
