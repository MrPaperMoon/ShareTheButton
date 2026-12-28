package mrpapermoon.customebutton.usecase

import androidx.datastore.core.IOException
import dev.zacsweers.metro.Inject
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
class SignInUseCase(
    private val auth: AuthRepository,
    private val contacts: ContactRepository,
    private val session: SessionRepository,
) {
    /**
     * @throws RemoteDataException if authentication or profile registration fails.
     * @throws IllegalStateException if the account changes during registration.
     * @throws IOException if the session cannot be saved.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class, IOException::class)
    suspend fun enterAsGuest() {
        val user = auth.currentUser ?: auth.signInAnonymously()
        register(user.id)
    }

    /**
     * @throws RemoteDataException if authentication or profile registration fails.
     * @throws IllegalStateException if the account changes during registration.
     * @throws IOException if the session cannot be saved.
     */
    @Throws(RemoteDataException::class, IllegalStateException::class, IllegalArgumentException::class, IOException::class)
    suspend fun enterWithGoogle(idToken: String) {
        register(auth.signInWithGoogle(idToken).id)
    }

    private suspend fun register(userId: String) {
        val contact = contacts.myContact()
        session.markRegistered(userId, contact.userId)
    }
}
