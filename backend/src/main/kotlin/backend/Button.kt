package backend

import kotlinx.serialization.Serializable

/**
 * Button shared by its owner and everyone who accepted the invitation.
 *
 * @property id Public button UUID used in invitations and presses.
 * @property color Packed ARGB accent.
 * @property title Label shown on the button and name checked when accepting an invitation.
 * @property actionText API field that repeats [title] on new buttons.
 * @property notificationText Message sent on each press.
 */
@Serializable
data class Button(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
)
