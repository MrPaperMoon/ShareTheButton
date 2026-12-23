package backend

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

private val random = SecureRandom()

/**
 * One server snapshot shared by every device receiving this press.
 *
 * @property sender Public identity of the authenticated member who pressed the button.
 * @property button Stored button as it was when the press was accepted.
 * @property sentAt Time of acceptance in milliseconds since the Unix epoch.
 * @property id SHA-256 based UUID, distinct even for repeat presses in the same millisecond.
 */
class ButtonPress(
    val sender: Person,
    val button: Button,
    val sentAt: Long = System.currentTimeMillis(),
) {
    val id: String = createId()

    private fun createId(): String {
        // Distinguish repeated presses of the same button in the same millisecond.
        val nonce = ByteArray(16).also(random::nextBytes)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("${sender.userId}:${button.id}:$sentAt:".encodeToByteArray())
        val hash = digest.digest(nonce)

        // Encode the first 128 bits of the hash as a UUIDv8, keeping the clients' UUID format.
        hash[6] = ((hash[6].toInt() and 0x0F) or 0x80).toByte()
        hash[8] = ((hash[8].toInt() and 0x3F) or 0x80).toByte()
        val bytes = ByteBuffer.wrap(hash)
        return UUID(bytes.long, bytes.long).toString()
    }
}
