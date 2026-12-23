package mrpapermoon.customebutton.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.util.asStateAccess

/** The setup window and the Profile tab observe the same account-scoped state. */
class ProfileViewModel(
    accountId: String,
    actor: ProfileActor,
    historyActor: NotificationHistoryActor,
) : ViewModel(), EventHandler {
    val viewState: StateFlow<ProfileViewState>
        field = MutableStateFlow(ProfileViewState())

    val history: StateFlow<HistoryState>
        field = MutableStateFlow(HistoryState())

    private val historyReducer = NotificationHistoryReducer(
        accountId, history.asStateAccess(), historyActor, viewModelScope
    )
    private val reducer = ProfileEventReducer(accountId, viewState.asStateAccess(), actor, viewModelScope)

    init {
        onEvent(ProfileEvent.Load)
    }

    override fun onEvent(event: Event) {
        if (event is HistoryEvent) historyReducer(event) else reducer(event)
    }

    internal companion object {
        val AccountId = CreationExtras.Key<String>()
    }
}
