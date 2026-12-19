package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.ui.share.InvitationActor
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationInternalEvent
import mrpapermoon.customebutton.ui.share.copyInvitationLink

class CopyInvitationLinkTest {
    @Test
    fun clipboardFailureIsReportedAsAnActionFailure() {
        val cause = IllegalStateException("Unavailable")
        val clipboard = ClipboardRepository { throw cause }
        val result = assertIs<InvitationInternalEvent.ActionFailed>(clipboard.copyInvitationLink("link"))
        assertEquals(UiError.State, result.error)
        assertSame(cause, result.cause)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun reducerCallbackReceivesTheOriginalClipboardException() = runTest {
        val cause = IllegalStateException("Unavailable")
        val actor = InvitationActor(ClipboardRepository { throw cause }, {})
        val received = TestState<InternalEvent?>(null)
        val reducer = object : EventReducer<InternalEvent?>(received.access, actor, backgroundScope) {
            override fun reduce(event: Event) = act(event)

            override fun onResult(request: Event, result: InternalEvent) {
                state.update { result }
            }
        }
        reducer(InvitationEvent.OnCopyClick("link"))
        runCurrent()
        assertSame(cause, assertIs<InvitationInternalEvent.ActionFailed>(received.value).cause)
    }

    @Test
    fun cancellationPropagatesWithoutProducingFeedback() {
        val clipboard = ClipboardRepository { throw CancellationException() }
        assertFailsWith<CancellationException> { clipboard.copyInvitationLink("link") }
    }
}
