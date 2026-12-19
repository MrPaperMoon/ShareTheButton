package mrpapermoon.customebutton.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.ui.welcome.WelcomeEnterMode
import mrpapermoon.customebutton.ui.welcome.WelcomeEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeEventReducer
import mrpapermoon.customebutton.ui.welcome.WelcomeInternalEvent
import mrpapermoon.customebutton.ui.welcome.WelcomeViewState

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateStateTest {
    private val guest = WelcomeEvent.SignIn(WelcomeEnterMode.GUEST)
    private val actor = TestActor()

    @Test
    fun retryStartsOneFlowAndAppliesItsResultToTheLatestState() = runTest {
        var current = WelcomeViewState()
        val state = StateAccess(read = { current }, updateIf = { condition, transform ->
            if (!current.progress) {
                transform(current)
                current = current.copy(error = UiError.Server)
            }
            val accepted = condition(current)
            if (accepted) current = transform(current)
            accepted
        })
        val reducer = WelcomeEventReducer(state, actor, backgroundScope)
        reducer(guest)
        runCurrent()
        assertTrue(current.progress)
        assertEquals(guest, actor.requests.single())

        current = current.copy(enabledEnterModes = emptySet())
        actor.reply(WelcomeInternalEvent.SignedIn)
        runCurrent()
        assertTrue(current.entered)
        assertTrue(current.enabledEnterModes.isEmpty())
    }

    @Test
    fun retryThatRejectsTheEventStartsNoFlow() = runTest {
        var current = WelcomeViewState()
        val state = StateAccess(read = { current }, updateIf = { condition, transform ->
            transform(current)
            current = current.copy(progress = true)
            condition(current)
        })
        val reducer = WelcomeEventReducer(state, actor, backgroundScope)
        reducer(guest)
        runCurrent()
        assertTrue(actor.requests.isEmpty())
    }
}
