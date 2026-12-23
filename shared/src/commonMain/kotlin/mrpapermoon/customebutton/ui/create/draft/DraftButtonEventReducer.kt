package mrpapermoon.customebutton.ui.create.draft

import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.ui.StateAccess

/** Applies field edits accepted by the creation wizard. */
class DraftButtonEventReducer(private val state: StateAccess<ButtonUiState>) {
    /**
     * Updates the draft used for both preview and saving.
     * Each CRLF pair, lone CR, LF or tab in the message becomes one space.
     * Existing spaces and underscores in the message are preserved.
     */
    fun reduce(event: DraftButtonEvent) {
        state.update { current ->
            when (event) {
                is DraftButtonEvent.ActionChanged -> current.copy(actionText = event.text.trimButtonText())
                is DraftButtonEvent.ColorChanged -> current.copy(color = event.color)
                is DraftButtonEvent.NotificationChanged -> current.copy(
                    notificationText = event.text.singleLineMessage(),
                )
                is DraftButtonEvent.TitleChanged -> current.copy(title = event.text.trimButtonText())
            }
        }
    }

    private fun String.trimButtonText() = replace(' ', '_')

    private fun String.singleLineMessage() = replace("\r\n", " ")
        .replace('\r', ' ')
        .replace('\n', ' ')
        .replace('\t', ' ')
}
