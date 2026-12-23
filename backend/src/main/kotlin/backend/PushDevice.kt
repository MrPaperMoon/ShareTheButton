package backend

/**
 * @property userId Public ID of the recipient who registered this installation.
 * @property token Private FCM registration token, excluded from diagnostic output.
 */
data class PushDevice(val userId: String, val token: String) {
    override fun toString() = "PushDevice(userId=$userId)"
}
