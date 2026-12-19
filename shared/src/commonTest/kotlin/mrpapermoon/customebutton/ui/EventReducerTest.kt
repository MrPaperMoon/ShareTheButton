package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.util.getAvailableProcessors

@OptIn(ExperimentalCoroutinesApi::class)
class EventReducerTest {
    private data class Input(val id: Int) : Event
    private data class Request(val id: Int) : Event
    private data class Output(val id: Int) : InternalEvent
    private val capacity = 24 * getAvailableProcessors()
    private val received = mutableListOf<Int>()
    private val actor = Actor { request -> flowOf(Output((request as Request).id)) }

    private fun TestScope.reducer() = object : EventReducer<Unit>(TestState(Unit).access, actor, backgroundScope) {
        override fun reduce(event: Event) {
            when (event) {
                is Input -> received += event.id
                is Request -> act(event)
            }
        }

        override fun onResult(request: Event, result: InternalEvent) {
            received += (result as Output).id
        }

        suspend fun collectRequest(id: Int) = collectResults(Request(id))
    }

    @Test
    fun actorRunsOnlyWhenRequestedAndDoesNotBlockLocalInput() = runTest {
        val reducer = reducer()
        reducer(Input(1))
        reducer(Request(2))
        reducer(Input(3))
        runCurrent()
        assertEquals(listOf(1, 3, 2), received)
    }

    @Test
    fun fullQueueRejectsNewInputAndPreservesAcceptedEventsInOrder() = runTest {
        val reducer = reducer()
        repeat(capacity + 1) { reducer(Input(it)) }
        runCurrent()
        assertEquals((0 until capacity).toList(), received)
        reducer(Input(capacity + 1))
        runCurrent()
        assertEquals(capacity + 1, received.last())
    }

    @Test
    fun completionWaitsForRoomWithoutDroppingQueuedInput() = runTest {
        val reducer = reducer()
        repeat(capacity) { reducer(Input(it)) }
        val result = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            reducer.collectRequest(capacity)
        }
        assertFalse(result.isCompleted)
        runCurrent()
        assertTrue(result.isCompleted)
        assertEquals((0..capacity).toList(), received)
    }

    @Test
    fun cancellingTheOwnerStopsTheConsumerAndPendingProducer() = runTest {
        val reducer = reducer()
        repeat(capacity) { reducer(Input(it)) }
        val result = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            reducer.collectRequest(capacity)
        }
        backgroundScope.cancel()
        runCurrent()
        reducer(Input(capacity + 1))
        runCurrent()
        assertTrue(result.isCancelled)
        assertTrue(received.isEmpty())
    }
}
