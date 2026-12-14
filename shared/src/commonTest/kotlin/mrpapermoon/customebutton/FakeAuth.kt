package mrpapermoon.customebutton

import kotlinx.coroutines.flow.MutableStateFlow
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.AuthUser

internal class FakeAuth : AuthRepository {
    override val userIds = MutableStateFlow<String?>(null)
    override val currentUser: AuthUser?
        get() = userIds.value?.let { AuthUser(it, null) }
    var anonymousAttempts = 0

    override suspend fun signInAnonymously(): AuthUser {
        anonymousAttempts++
        userIds.value = "guest"
        return checkNotNull(currentUser)
    }

    override suspend fun signInWithGoogle(idToken: String): AuthUser {
        userIds.value = "google"
        return checkNotNull(currentUser)
    }

    override suspend fun getIdToken(userId: String): String {
        check(userIds.value == userId)
        return "test-$userId"
    }

    override fun signOut() {
        userIds.value = null
    }
}
