package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow
import mrpapermoon.customebutton.data.RemoteDataException

/**
 * @property userId Public ID used by contact invitations.
 * @property name Display name verified when connecting.
 */
@kotlinx.serialization.Serializable
data class Contact(val userId: String, val name: String)

interface ContactRepository {
    /** Requests an initial snapshot on subscription and a fresh one after each successful [connect]. */
    val contactChanges: Flow<Unit>

    /** Fetches the signed-in user's contacts once. */
    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun contacts(): List<Contact>

    /** Returns the current user's profile, creating it on first use. */
    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun myContact(): Contact

    /** Adds the invited person and the current user to each other's lists. */
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun connect(person: Contact)
}
