package mrpapermoon.customebutton.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/**
 * Owns the sign-in snapshot observed by Compose and the scope of the current attempt.
 *
 * Recreating the Android view can reattach to [viewState] without resubmitting the sign-in
 * request. [WelcomeEventReducer] decides whether a new tap can start another attempt.
 */
@Inject
class WelcomeViewModel(actor: WelcomeActor) : ViewModel(), EventHandler {
    /** Sign-in progress and feedback for the welcome screen. */
    val viewState: StateFlow<WelcomeViewState>
        field = MutableStateFlow(WelcomeViewState())

    private val reducer = WelcomeEventReducer(viewState.asStateAccess(), actor, viewModelScope)

    override fun onEvent(event: Event) = reducer(event)
}
