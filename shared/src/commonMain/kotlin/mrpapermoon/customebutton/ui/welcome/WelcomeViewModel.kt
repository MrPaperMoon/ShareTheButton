package mrpapermoon.customebutton.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.ui.stickToEvent
import mrpapermoon.customebutton.usecase.SignInUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

@Inject
class WelcomeViewModel(private val signInUseCase: SignInUseCase) : ViewModel(), EventHandler {
    /** Sign-in progress, completion and pending feedback. */
    val viewState: StateFlow<WelcomeViewState>
        field = MutableStateFlow(WelcomeViewState())

    override fun onEvent(event: Event) {
        stickToEvent<WelcomeEvent>(event)
        val previous = viewState.value
        val next = previous.reduce(event)
        viewState.value = next
        if (!previous.progress && next.progress) viewModelScope.launch { signIn() }
    }

    private suspend fun signIn() {
        val result = runCatchingExceptions {
            signInUseCase.enterAsGuest()
            WelcomeEvent.SignedIn
        }.getOrElse { error ->
            WelcomeEvent.Failed(error.reportFailure("Guest entry failed"))
        }
        onEvent(result)
    }
}

private fun WelcomeViewState.reduce(event: WelcomeEvent): WelcomeViewState = when (event) {
    is WelcomeEvent.SignIn -> if (progress || entered || event.enterMode !in enabledEnterModes) {
        this
    } else {
        copy(progress = true, error = null)
    }
    WelcomeEvent.SignedIn -> copy(progress = false, entered = true)
    is WelcomeEvent.Failed -> copy(progress = false, error = event.error)
    WelcomeEvent.ErrorShown -> copy(error = null)
}
