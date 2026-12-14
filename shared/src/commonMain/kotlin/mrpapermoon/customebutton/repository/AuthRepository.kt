package mrpapermoon.customebutton.repository

import kotlinx.coroutines.flow.Flow
import mrpapermoon.customebutton.data.RemoteDataException

/**
 * @property id Provider identity, distinct from the public contact ID.
 * @property displayName Optional provider-supplied name.
 */
data class AuthUser(val id: String, val displayName: String?)

interface AuthRepository {
    /** Current provider account, or null when signed out. */
    val currentUser: AuthUser?
    /** Tracks account changes including sign-out. */
    val userIds: Flow<String?>

    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun signInAnonymously(): AuthUser

    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class)
    suspend fun signInWithGoogle(idToken: String): AuthUser

    @Throws(RemoteDataException::class, IllegalStateException::class)
    suspend fun getIdToken(userId: String): String

    fun signOut()
}
