package mrpapermoon.customebutton.ui.welcome

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.usecase.SignInUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

@Inject
class WelcomeActor(private val signInUseCase: SignInUseCase) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        return flow {
            if (event is WelcomeEvent.SignIn) emit(signIn(event.enterMode))
        }
    }

    private suspend fun signIn(mode: WelcomeEnterMode): WelcomeInternalEvent {
        val result = runCatchingExceptions {
            when (mode) {
                WelcomeEnterMode.GUEST -> signInUseCase.enterAsGuest()
                WelcomeEnterMode.APPLE_OAUTH, WelcomeEnterMode.GOOGLE_OAUTH ->
                    error("Unsupported sign-in method")
            }
            WelcomeInternalEvent.SignedIn
        }

        return result.getOrElse { error ->
            val uiError = error.reportFailure { "Sign-in failed" }
            WelcomeInternalEvent.Failed(uiError)
        }
    }
}
