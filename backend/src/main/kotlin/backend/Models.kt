package backend

import kotlinx.serialization.Serializable

@Serializable
data class Person(val userId: String, val name: String)

@Serializable
internal data class Register(val name: String? = null)

@Serializable
internal data class JoinButton(val id: String, val name: String)

@Serializable
internal data class Device(val token: String, val previousToken: String? = null)

class ApiError(val status: Int, val code: String? = null) : RuntimeException()
