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

class ApiError(val status: Int) : RuntimeException()
