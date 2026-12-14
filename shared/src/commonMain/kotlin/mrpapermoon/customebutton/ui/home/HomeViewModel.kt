package mrpapermoon.customebutton.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.ui.stickToEvent
import mrpapermoon.customebutton.util.runCatchingExceptions

/**
 * Presentation model mapping repository button updates to [HomeViewState].
 *
 * The model starts observing [ButtonRepository.buttons] when created and remains subscribed
 * until it is cleared. The initial state contains an empty list until the repository emits the first
 * snapshot. Collection failures retain the latest snapshot.
 *
 * @param repository Local button source.
 * @property viewState Current list state.
 */
@Inject
class HomeViewModel(repository: ButtonRepository) : ViewModel(), EventHandler {
    /** Pending list or synchronization failure, independent of the cached buttons. */
    val error: StateFlow<UiError?>
        field = MutableStateFlow(null)

    init {
        viewModelScope.launch {
            runCatchingExceptions {
                repository.load()
            }.onFailure { error ->
                onEvent(HomeEvent.Failed(error.reportFailure("Button sync failed")))
            }
        }
    }

    val viewState = repository.buttons
        .map { HomeViewState(buttons = it) }
        .catch { onEvent(HomeEvent.Failed(it.reportFailure("Reading buttons failed"))) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeViewState())

    override fun onEvent(event: Event) {
        stickToEvent<HomeEvent>(event)
        when (event) {
            is HomeEvent.Failed -> error.value = event.error
            HomeEvent.ErrorShown -> error.value = null
            is HomeEvent.OnAppBarActionClick -> Unit
        }
    }
}
