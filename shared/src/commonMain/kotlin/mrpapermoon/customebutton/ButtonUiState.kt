package mrpapermoon.customebutton

/**
 * Holds the fields being edited before a button exists in storage.
 *
 * Form and review share these values until the user leaves creation or saves successfully.
 * [mrpapermoon.customebutton.ui.create.CreateButtonViewState] owns the separate save status.
 *
 * @property color Background as packed sRGB ARGB.
 * @property title Text on the button and the heading in the list and notification.
 * @property notificationText Message displayed below the heading.
 */
data class ButtonUiState(
    val color: Int = 0xFFF4A7C1.toInt(),
    val title: String = "",
    val notificationText: String = "",
) {

    /** Whether any required text is missing. */
    val hasEmptyFields: Boolean
        get() = title.isBlank() || notificationText.isBlank()
}
