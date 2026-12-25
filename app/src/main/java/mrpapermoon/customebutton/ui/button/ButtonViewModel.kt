package mrpapermoon.customebutton.ui.button

import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.SavedStateRegistry
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mrpapermoon.customebutton.ButtonUiState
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
@Inject
class ButtonViewModel(
    createActor: CreateButtonActor,
    private val shareActorFactory: ShareButtonActor.Factory,
) : ViewModel(), EventHandler {
    /** Editor step and save result observed by the editor and navigation. */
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
    private var existingButton: ButtonSelection.Existing? = null

    private val selection: ButtonSelection?
        get() = creationState.value.createdButton?.let(ButtonSelection::Created) ?: existingButton

    internal fun selectButton(id: String) {
        existingButton = ButtonSelection.Existing(id)
    }

    /** Persist only the ID. A new process must verify access before showing a link. */
    internal fun attach(registry: SavedStateRegistry) {
        if (registry.getSavedStateProvider(SELECTION_KEY) != null) return

        val restoredId = registry.consumeRestoredStateForKey(SELECTION_KEY)?.getString(SELECTION_KEY)
        if (selection == null && !restoredId.isNullOrBlank()) selectButton(restoredId)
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
}
