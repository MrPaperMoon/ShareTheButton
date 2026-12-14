package mrpapermoon.customebutton.data

import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.AuthUser

@Inject
class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {
    override val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    override val userIds = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signInAnonymously(): AuthUser = authenticate {
        checkNotNull(auth.signInAnonymously().await().user).toAuthUser()
    }

    override suspend fun signInWithGoogle(idToken: String): AuthUser = authenticate {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        checkNotNull(auth.signInWithCredential(credential).await().user).toAuthUser()
    }

    override suspend fun getIdToken(userId: String): String = authenticate {
        val user = checkNotNull(auth.currentUser)
        check(user.uid == userId) { "Account changed" }
        checkNotNull(user.getIdToken(false).await().token)
    }

    @Throws(RemoteDataException::class, IllegalStateException::class)
    private inline fun <T> authenticate(block: () -> T): T = try {
        block()
    } catch (error: FirebaseException) {
        val code = when {
            error is FirebaseAuthException -> error.errorCode
            error.message?.contains("CONFIGURATION_NOT_FOUND") == true -> "CONFIGURATION_NOT_FOUND"
            else -> error.javaClass.simpleName
        }
        throw RemoteDataException("Firebase Auth: $code", error)
    }

    override fun signOut() = auth.signOut()

    private fun FirebaseUser.toAuthUser() = AuthUser(uid, displayName)
}
