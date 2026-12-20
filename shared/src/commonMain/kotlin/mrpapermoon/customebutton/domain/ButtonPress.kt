package mrpapermoon.customebutton.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mrpapermoon.customebutton.repository.Contact
import kotlin.uuid.Uuid

/** Sender and button as they were when the press was sent. IDs are public backend IDs. */
@Serializable
@ConsistentCopyVisibility
data class ButtonPress private constructor(
    val id: String,
    val sender: Contact,
    val recipientId: String,
    val buttonId: String,
    val title: String,
    val message: String,
    val color: Int,
) {
    init {
        require(listOf(id, sender.userId, recipientId, buttonId).all { Uuid.parseOrNull(it)?.toString() == it })
        require(sender.userId != recipientId)
        require(sender.name.isValidText(80) && title.isValidText(40) && message.isValidText(200))
    }

    fun encode(): String = Json.encodeToString(this)

    companion object {
        fun parse(data: Map<String, String>): ButtonPress? {
            if (data["type"] != "button_press") return null
            return validated {
                ButtonPress(
                    id = data["pressId"] ?: return null,
                    sender = Contact(data["senderId"] ?: return null, data["senderName"] ?: return null),
                    recipientId = data["recipientId"] ?: return null,
                    buttonId = data["buttonId"] ?: return null,
                    title = data["title"] ?: return null,
                    message = data["notificationText"] ?: return null,
                    color = data["color"]?.toIntOrNull() ?: return null,
                )
            }
        }

        fun decode(encoded: String): ButtonPress? = validated { Json.decodeFromString<ButtonPress>(encoded) }

        private inline fun validated(block: () -> ButtonPress): ButtonPress? = try {
            block()
        } catch (_: IllegalArgumentException) {
            null
        }

        private fun String.isValidText(limit: Int) = isNotBlank() && length <= limit && none(Char::isISOControl)
    }
}
