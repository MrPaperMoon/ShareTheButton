package backend

fun interface PushSender {
    /**
     * Send one copy of [press] to [device], restricted to that installation's Android package
     * and addressed to its registered owner.
     * A successful result means the provider accepted the message. Delivery is not guaranteed.
     * Only [PushResult.UNREGISTERED] permits removing the token.
     */
    suspend fun send(device: PushDevice, press: ButtonPress): PushResult
}
