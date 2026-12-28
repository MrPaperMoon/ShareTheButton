package mrpapermoon.customebutton.entity

/**
 * Shared button model passed across repository and presentation boundaries.
 *
 * Describes button identity, appearance and notification text. The color is a packed sRGB ARGB value.
 *
 * The same model is used for a freshly created button and one loaded by a backend.
 * The same ID identifies this button in local storage, the API and invitation links.
 *
 * @property id Button identifier.
 * @property color Background as packed sRGB ARGB.
 * @property title Text on the button and heading in the list and notification preview.
 * @property actionText Label required by the existing API. New buttons repeat [title] here.
 * @property notificationText Message displayed below the title and sent with the sender's name on a press.
 */
@kotlinx.serialization.Serializable
data class SharedButton(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String
) {
    val isStub: Boolean
        get() = id == NO_ID

    companion object {
        private const val NO_ID = "NO_ID"

        fun stub() = SharedButton(
            id = NO_ID,
            color = 0xFF00FFFF.toInt(),
            title = "",
            actionText = "",
            notificationText = "",
        )
    }
}
