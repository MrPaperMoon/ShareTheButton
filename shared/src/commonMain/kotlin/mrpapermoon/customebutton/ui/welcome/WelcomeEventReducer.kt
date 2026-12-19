package mrpapermoon.customebutton.ui.welcome

import kotlinx.coroutines.CoroutineScope
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventReducer
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.StateAccess

/** Commits progress before starting sign-in so a second tap cannot start another attempt. */
class WelcomeEventReducer(
    state: StateAccess<WelcomeViewState>,
    actor: Actor,
    scope: CoroutineScope,
) : EventReducer<WelcomeViewState>(state, actor, scope) {
    override fun reduce(event: Event) {
        when (event) {
            is WelcomeEvent.SignIn -> {
                val accepted = state.updateIf(
                    { !it.progress && !it.entered && event.enterMode in it.enabledEnterModes },
                    { it.copy(progress = true, error = null) },
                )
                if (accepted) act(event)
            }

            WelcomeEvent.ErrorShown -> state.update { it.copy(error = null) }
        }
    }

    override fun onResult(request: Event, result: InternalEvent) {
        state.updateIf({ it.progress }) { current ->
            when (result) {
                WelcomeInternalEvent.SignedIn -> current.copy(progress = false, entered = true)
                is WelcomeInternalEvent.Failed -> current.copy(progress = false, error = result.error)
                else -> current
            }
        }
    }
}
