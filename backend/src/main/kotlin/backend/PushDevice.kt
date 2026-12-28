package backend

/**
 * One installation selected for a press, with the package restriction registered for this token.
 *
 * @property userId Public ID of the recipient who registered this installation.
 * @property token Private FCM registration token, excluded from diagnostic output.
 * @property packageName Android application ID that FCM must match for this installation.
 */
data class PushDevice(val userId: String, val token: String, val packageName: String) {
    override fun toString() = "PushDevice(userId=$userId)"
}
