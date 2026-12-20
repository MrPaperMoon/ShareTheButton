package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow

/**
 * @property userId The identity provider's private user ID, used for authenticated requests.
 * @property contactId Public backend ID used for invitations and push delivery. Older sessions
 * have only the provider ID until the next successful token sync.
 */
data class RegisteredAccount(val userId: String, val contactId: String? = null)

interface SessionRepository {
    /** Emits the authenticated account and its public contact ID after registration. */
    fun activeAccounts(): Flow<RegisteredAccount?>

    /** Persists the registered account if it is still active. */
    @Throws(IllegalStateException::class, androidx.datastore.core.IOException::class)
    suspend fun markRegistered(userId: String, contactId: String)
}
