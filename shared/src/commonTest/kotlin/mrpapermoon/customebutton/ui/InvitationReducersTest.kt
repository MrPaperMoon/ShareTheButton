package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.contacts.ContactInviteEventReducer
import mrpapermoon.customebutton.ui.contacts.ContactInviteState
import mrpapermoon.customebutton.ui.share.ContactInviteInternalEvent
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationInternalEvent
import mrpapermoon.customebutton.ui.share.InvitationLinkState
import mrpapermoon.customebutton.ui.share.ShareButtonEvent
import mrpapermoon.customebutton.ui.share.ShareButtonEventReducer
import mrpapermoon.customebutton.ui.share.ShareButtonInternalEvent
import mrpapermoon.customebutton.ui.share.ShareButtonViewState

@OptIn(ExperimentalCoroutinesApi::class)
class InvitationReducersTest {
    private val button = SharedButton("1", -1, "Button", "Tap", "Hello")
    private val qr = QrImage(1, 1, intArrayOf(0))
    private val actor = TestActor()
    private val state = TestState(ShareButtonViewState())

    @Test
    fun onlyAReadyButtonAcceptsOnePressAtATime() = runTest {
        val reducer = ShareButtonEventReducer(state.access, actor, backgroundScope)
        reducer(InvitationEvent.Started)
        runCurrent()
        reducer(ShareButtonEvent.Press)
        runCurrent()
        assertSame(InvitationEvent.Started, actor.requests.single())
        actor.reply(ShareButtonInternalEvent.LinkPrepared(button, "link"), index = 0)
        runCurrent()
        val ready = state.value
        reducer(ShareButtonEvent.Press)
        runCurrent()
        assertFalse(state.value.canPress)
        reducer(ShareButtonEvent.Press)
        runCurrent()
        assertEquals(2, actor.requests.size)
        actor.reply(ShareButtonInternalEvent.PressFinished, index = 0)
        runCurrent()
        assertTrue(state.value.isSending)
        actor.reply(ShareButtonInternalEvent.QrPrepared(qr), index = 0)
        runCurrent()
        assertTrue(state.value.isSending)
        actor.reply(InvitationInternalEvent.ActionFailed(UiError.Server, cause = null))
        runCurrent()
        actor.reply(ShareButtonInternalEvent.PressFinished)
        runCurrent()
        assertTrue(state.value.canPress)
        assertEquals(UiError.Server, assertIs<InvitationEffect.Failure>(state.value.effect).error)
        reducer(InvitationEvent.MessageShown)
        runCurrent()
        assertEquals(ready.copy(qr = qr), state.value)
    }

    @Test
    fun qrFailureKeepsTheButtonPressableAndAllowsOneLinkRetry() = runTest {
        val reducer = ShareButtonEventReducer(state.access, actor, backgroundScope)
        reducer(InvitationEvent.Started)
        runCurrent()
        actor.reply(ShareButtonInternalEvent.LinkPrepared(button, "link"))
        runCurrent()
        actor.reply(InvitationInternalEvent.PreparationFailed(UiError.State))
        runCurrent()
        assertTrue(state.value.canPress)
        assertNull(state.value.linkState.link)
        reducer(InvitationEvent.Retry)
        runCurrent()
        assertSame(InvitationLinkState.Loading, state.value.linkState)
        assertNull(state.value.effect)
        reducer(InvitationEvent.Retry)
        runCurrent()
        assertEquals(2, actor.requests.size)
    }

    @Test
    fun contactRetryAndFeedbackPreserveThePreparedInvitation() = runTest {
        val contact = TestState(ContactInviteState())
        val reducer = ContactInviteEventReducer(contact.access, actor, backgroundScope)
        reducer(InvitationEvent.Started)
        runCurrent()
        actor.reply(InvitationInternalEvent.PreparationFailed(UiError.Server))
        runCurrent()
        reducer(InvitationEvent.Retry)
        runCurrent()
        assertEquals(ContactInviteState(), contact.value)
        val person = Contact("1", "Alice")
        actor.reply(ContactInviteInternalEvent.Prepared(person, "link", qr))
        runCurrent()
        assertSame(person, contact.value.person)
        assertSame(qr, contact.value.qr)
        val ready = contact.value
        reducer(InvitationEvent.Retry)
        runCurrent()
        reducer(InvitationEvent.OnCopyClick("old"))
        runCurrent()
        assertEquals(2, actor.requests.size)
        val click = InvitationEvent.OnCopyClick("link")
        reducer(click)
        runCurrent()
        assertSame(click, actor.requests.last())
        assertSame(ready, contact.value)
        actor.reply(InvitationInternalEvent.LinkCopied)
        runCurrent()
        assertSame(InvitationEffect.OnCopyLink, contact.value.effect)
        reducer(InvitationEvent.MessageShown)
        runCurrent()
        assertEquals(ready, contact.value)
    }
}
