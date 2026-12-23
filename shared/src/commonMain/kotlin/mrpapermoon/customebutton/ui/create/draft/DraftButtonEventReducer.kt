package mrpapermoon.customebutton.ui.create.draft

import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.StateAccess

/** Applies field edits accepted by the creation wizard. */
class DraftButtonEventReducer(private val state: StateAccess<ButtonUiState>) {
    fun reduce(event: DraftButtonEvent) {
        state.update { current ->
            when (event) {
                is DraftButtonEvent.ActionChanged -> current.copy(actionText = event.text.trimButtonText())
                is DraftButtonEvent.ColorChanged -> current.copy(color = event.color)
                is DraftButtonEvent.IconChanged -> current.copy(icon = event.icon)
                is DraftButtonEvent.NotificationChanged -> current.copy(notificationText = event.text.trimButtonText())
                is DraftButtonEvent.TitleChanged -> current.copy(title = event.text.trimButtonText())
            }
        }
    }

    private fun String.trimButtonText() = replace(' ', '_')
}
