package mrpapermoon.customebutton.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.entity.NotificationEntry
import mrpapermoon.customebutton.entity.NotificationPage
import mrpapermoon.customebutton.ui.profile.HistoryEvent
import mrpapermoon.customebutton.ui.profile.HistoryFailed
import mrpapermoon.customebutton.ui.profile.HistoryFailure
import mrpapermoon.customebutton.ui.profile.HistoryLoaded
import mrpapermoon.customebutton.ui.profile.HistoryRequest
import mrpapermoon.customebutton.ui.profile.HistoryState
import mrpapermoon.customebutton.ui.profile.NotificationHistoryReducer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationHistoryReducerTest {
    private val state = TestState(HistoryState())
    private val actor = TestActor()

    private fun page(vararg ids: Long, next: Long? = null) = NotificationPage(
        ids.map { NotificationEntry(it, it % 2 == 0L, "Sam", "Title", "Text", it) }, next
    )

    @Test
    fun concurrentLoadsAreCoalescedAndFailurePreservesRowsAndCursorForRetry() = runTest {
        val reducer = NotificationHistoryReducer("user", state.access, actor, backgroundScope)
        reducer(HistoryEvent.More)
        runCurrent()
        assertTrue(actor.requests.isEmpty())
        reducer(HistoryEvent.Refresh)
        reducer(HistoryEvent.Refresh)
        runCurrent()
        assertEquals(HistoryRequest("user", null), actor.requests.single())
        val first = page(3, 2, next = 2)
        actor.reply(HistoryLoaded(first))
        runCurrent()
        reducer(HistoryEvent.More)
        reducer(HistoryEvent.More)
        runCurrent()
        assertEquals(2, actor.requests.size)
        assertEquals(HistoryRequest("user", 2), actor.requests.last())
        actor.reply(HistoryFailed(UiError.Server))
        runCurrent()
        val failure = HistoryFailure(HistoryEvent.More, UiError.Server)
        assertEquals(HistoryState(first, failure = failure), state.value)
        reducer(failure.operation)
        runCurrent()
        assertEquals(HistoryRequest("user", 2), actor.requests.last())
        actor.reply(HistoryLoaded(page(1)))
        runCurrent()
        assertEquals(HistoryState(page(3, 2, 1)), state.value)
        reducer(HistoryEvent.More)
        runCurrent()
        assertEquals(3, actor.requests.size)
    }

    @Test
    fun refreshKeepsOverlappingPagesAndDropsTheTailWhenThereIsAGap() = runTest {
        val reducer = NotificationHistoryReducer("user", state.access, actor, backgroundScope)
        fun refresh(newPage: NotificationPage) {
            reducer(HistoryEvent.Refresh)
            runCurrent()
            assertEquals(HistoryRequest("user", null), actor.requests.last())
            actor.reply(HistoryLoaded(newPage))
            runCurrent()
        }
        refresh(page(4, 3, 2, next = 2))
        refresh(page(5, 4, next = 4))
        val merged = page(5, 4, 3, 2, next = 2)
        assertEquals(merged, state.value.page)
        reducer(HistoryEvent.Refresh)
        runCurrent()
        actor.reply(HistoryFailed(UiError.Server))
        runCurrent()
        assertEquals(merged, state.value.page)
        assertEquals(HistoryEvent.Refresh, state.value.failure?.operation)
        refresh(page(10, 9, next = 9))
        assertEquals(HistoryState(page(10, 9, next = 9)), state.value)
        refresh(page())
        assertNull(state.value.failure)
        assertEquals(page(), state.value.page)
    }
}
