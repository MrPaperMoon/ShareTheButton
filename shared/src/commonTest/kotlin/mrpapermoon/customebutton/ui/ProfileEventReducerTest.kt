package mrpapermoon.customebutton.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.repository.ProfilePatch
import mrpapermoon.customebutton.ui.profile.ProfileEditor
import mrpapermoon.customebutton.ui.profile.ProfileEvent
import mrpapermoon.customebutton.ui.profile.ProfileEventReducer
import mrpapermoon.customebutton.ui.profile.ProfileFailed
import mrpapermoon.customebutton.ui.profile.ProfileReceived
import mrpapermoon.customebutton.ui.profile.ProfileRequest
import mrpapermoon.customebutton.ui.profile.ProfileViewState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileEventReducerTest {
    private val pending = UserProfile("Guest", "", Avatar(-1, -16777216, "♥"), false)
    private val saved = pending.copy(setupCompleted = true)
    private val state = TestState(ProfileViewState())
    private val actor = TestActor()

    @Test
    fun interruptedSetupAndNetworkFailuresNeverCompleteTheForm() = runTest {
        val reducer = ProfileEventReducer("guest", state.access, actor, backgroundScope)
        reducer(ProfileEvent.Load)
        reducer(ProfileEvent.Load)
        runCurrent()
        assertEquals(ProfileRequest("guest"), actor.requests.single())
        actor.reply(ProfileFailed(UiError.Server))
        runCurrent()
        assertFalse(state.value.ready)
        assertFalse(state.value.busy)
        reducer(ProfileEvent.Load)
        runCurrent()
        actor.reply(ProfileReceived(pending))
        reducer(ProfileEvent.Cancel)
        runCurrent()
        assertEquals(ProfileEditor.Setup, state.value.editor)
        reducer(ProfileEvent.Skip)
        reducer(ProfileEvent.Save(pending))
        runCurrent()
        assertEquals(3, actor.requests.size)
        assertEquals(ProfileRequest("guest", ProfilePatch(skip = true)), actor.requests.last())
        actor.reply(ProfileFailed(UiError.Server))
        runCurrent()
        assertFalse(state.value.ready)
        assertEquals(ProfileEditor.Setup, state.value.editor)
        assertEquals(UiError.Server, state.value.error)
        reducer(ProfileEvent.Save(pending.copy(name = " Alice ", status = " 🦊 ")))
        runCurrent()
        assertEquals(ProfileRequest("guest", ProfilePatch("Alice", "🦊", pending.avatar)), actor.requests.last())
        actor.reply(ProfileReceived(saved.copy(name = "Alice", status = "🦊")))
        runCurrent()
        assertTrue(state.value.ready)
        assertNull(state.value.editor)
        assertNull(state.value.error)
    }

    @Test
    fun completedSetupCannotReopenAndFailedEditPreservesTheCurrentProfile() = runTest {
        val reducer = ProfileEventReducer("uid", state.access, actor, backgroundScope)
        reducer(ProfileEvent.Load)
        runCurrent()
        actor.reply(ProfileReceived(saved))
        runCurrent()
        reducer(ProfileEvent.Edit(ProfileEditor.Setup))
        reducer(ProfileEvent.Skip)
        runCurrent()
        assertNull(state.value.editor)
        assertEquals(1, actor.requests.size)
        reducer(ProfileEvent.Edit(ProfileEditor.Status))
        reducer(ProfileEvent.Save(saved.copy(name = "ignored", status = "🦜")))
        reducer(ProfileEvent.Cancel)
        runCurrent()
        assertEquals(ProfileRequest("uid", ProfilePatch(status = "🦜")), actor.requests.last())
        actor.reply(ProfileFailed(UiError.Input))
        runCurrent()
        assertEquals(saved, state.value.profile)
        assertEquals(ProfileEditor.Status, state.value.editor)
        reducer(ProfileEvent.Cancel)
        runCurrent()
        assertEquals(ProfileViewState(profile = saved), state.value)
    }
}
