package mrpapermoon.customebutton.ui.button

import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.SavedStateRegistry
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.CreateButtonActor
import mrpapermoon.customebutton.ui.create.CreateButtonEventReducer
import mrpapermoon.customebutton.ui.create.CreateButtonViewState
import mrpapermoon.customebutton.ui.share.ButtonSelection
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.share.ShareButtonEvent
import mrpapermoon.customebutton.ui.share.ShareButtonEventReducer
import mrpapermoon.customebutton.ui.share.ShareButtonViewState
import mrpapermoon.customebutton.util.asStateAccess

private const val SELECTION_KEY = "button.selection"

/** One visit to the button graph owns the draft and the invitation for that same button. */
@AssistedInject
class ButtonViewModel(
    createActor: CreateButtonActor,
    @Assisted selected: ButtonSelection.Existing?,
    private val shareActorFactory: ShareButtonActor.Factory,
) : ViewModel(), EventHandler {
    /** Editor step and the published button available after a successful save. */
    val creationState: StateFlow<CreateButtonViewState>
        field = MutableStateFlow(CreateButtonViewState())

    /** Editable text and color retained throughout creation. */
    val draftState: StateFlow<ButtonUiState>
        field = MutableStateFlow(ButtonUiState())

    /** Link, QR code and press status for the current button. */
    val invitationState: StateFlow<ShareButtonViewState>
        field = MutableStateFlow(ShareButtonViewState())

    private val editor = CreateButtonEventReducer(
        creationState.asStateAccess(),
        draftState.asStateAccess(),
        createActor,
        viewModelScope,
    )
    private var invitation: ShareButtonEventReducer? = null
    private var existingButton = selected

    private val selection: ButtonSelection?
        get() = creationState.value.createdButton?.let(ButtonSelection::Created) ?: existingButton

    /** Replace the editor only once its save has succeeded and the editor is active. */
    internal suspend fun onEditorResumed(navigation: Navigator) {
        creationState.first { it.createdButton != null }
        navigation.open(ButtonRoute.Share(), replace = ButtonRoute.Create)
    }

    /** Persist only the ID. A new process must verify access before showing a link. */
    internal fun attach(registry: SavedStateRegistry) {
        if (registry.getSavedStateProvider(SELECTION_KEY) != null) return

        val restoredId = registry.consumeRestoredStateForKey(SELECTION_KEY)?.getString(SELECTION_KEY)
        if (selection == null && !restoredId.isNullOrBlank()) {
            existingButton = ButtonSelection.Existing(restoredId)
        }
        registry.registerSavedStateProvider(SELECTION_KEY) {
            Bundle().apply { putString(SELECTION_KEY, selection?.id) }
        }
    }

    /** Prepare once per visit, or leave a restored invitation that has no selection. */
    internal suspend fun openInvitation(onBack: suspend () -> Unit) {
        if (invitation != null) return
        val button = selection ?: return onBack()
        invitation = ShareButtonEventReducer(
            invitationState.asStateAccess(),
            shareActorFactory.create(button),
            viewModelScope,
        )
        onEvent(InvitationEvent.Started)
    }

    override fun onEvent(event: Event) {
        if (event is ShareButtonEvent) invitation?.invoke(event) else editor(event)
    }

    /** A direct entry supplies the selected button. A new editor starts without a selection. */
    @AssistedFactory
    fun interface Factory {
        fun create(selected: ButtonSelection.Existing?): ButtonViewModel
    }
}
