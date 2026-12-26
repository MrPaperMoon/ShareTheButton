package mrpapermoon.customebutton.ui.create.draft

import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.domain.normalizeButtonText
import mrpapermoon.customebutton.ui.StateAccess

/** Applies field edits accepted by the creation flow. */
internal class DraftButtonEventReducer(private val state: StateAccess<ButtonUiState>) {
    fun reduce(event: DraftButtonEvent) {
        state.update { current ->
            when (event) {
                is DraftButtonEvent.ActionChanged -> current.copy(actionText = event.text.forInput())
                is DraftButtonEvent.ColorChanged -> current.copy(color = event.color)
                is DraftButtonEvent.NotificationChanged -> current.copy(notificationText = event.text.forInput())
                is DraftButtonEvent.TitleChanged -> current.copy(title = event.text.forInput())
            }
        }
    }

    private fun String.forInput() = normalizeButtonText(this, editing = true)
}
