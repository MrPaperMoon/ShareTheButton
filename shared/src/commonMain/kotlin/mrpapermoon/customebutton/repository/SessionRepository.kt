package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /** Emits the authenticated ID only after the backend has accepted this account. */
    fun activeUserIds(): Flow<String?>
    /** Persists the registered account if it is still active. */
    @Throws(IllegalStateException::class, androidx.datastore.core.IOException::class)
    suspend fun markRegistered(userId: String)
}
