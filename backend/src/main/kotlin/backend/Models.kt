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
internal data class Device(val token: String, val previousToken: String? = null)

/** Snapshot produced by the server, shared by all installations of one recipient. */
data class ButtonPress(val id: String, val sender: Person, val recipientId: String, val button: Button)

@Serializable
internal data class DeliveryReport(val accepted: Int, val failed: Int)

class ApiError(val status: Int, val code: String? = null) : RuntimeException()
