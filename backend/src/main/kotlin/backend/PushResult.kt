package backend

/** Provider response for one installation. */
enum class PushResult {
    /** Accepted by the provider. */
    SENT,

    /** The provider confirmed that this registration is no longer valid. */
    UNREGISTERED,

    /** Sending failed without proof that the registration is invalid. */
    FAILED,
}
