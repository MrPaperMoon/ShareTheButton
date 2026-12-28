package mrpapermoon.customebutton.repository

import androidx.datastore.core.IOException
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /** Emits the registered account, or null until both IDs are available for the current user. */
    fun activeAccounts(): Flow<RegisteredAccount?>

    /** Persists the registered account if it is still active. */
    @Throws(IllegalStateException::class, IOException::class)
    suspend fun markRegistered(userId: String, contactId: String)
}
