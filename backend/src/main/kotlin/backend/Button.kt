package backend

import kotlinx.serialization.Serializable

/**
 * Button shared by its owner and everyone who accepted the invitation.
 *
 * @property id Public button UUID used in invitations and presses.
 * @property color Packed ARGB accent.
 * @property title Name checked when joining the button.
 * @property actionText Label shown on the button.
 * @property notificationText Message sent on each press.
 * @property icon Stable name (`message`, `heart` or `work`). Older requests omit it and default to `message`.
 */
@Serializable
data class Button(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
    val icon: String = "message",
)
