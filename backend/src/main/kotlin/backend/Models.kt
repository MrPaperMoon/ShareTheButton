package backend

import kotlinx.serialization.Serializable

@Serializable
data class Person(val userId: String, val name: String)

@Serializable
data class Button(
    val id: String,
    val color: Int,
    val title: String,
    val actionText: String,
    val notificationText: String,
)

@Serializable
internal data class Register(val name: String? = null)

@Serializable
internal data class JoinButton(val id: String, val name: String)

@Serializable
internal data class Device(val token: String)

@Serializable
internal data class DeliveryReport(val accepted: Int, val failed: Int)

/** One row per recipient, regardless of how many devices accepted the same push. */
@Serializable
internal data class NotificationEntry(
    val id: Long,
    val incoming: Boolean,
    val peerName: String,
    val title: String,
    val message: String,
    val sentAtMillis: Long,
)

@Serializable
internal data class NotificationPage(
    val items: List<NotificationEntry>,
    val nextBefore: Long? = null,
)

class ApiError(val status: Int) : RuntimeException()
