package mrpapermoon.customebutton.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository

/** Stores profiles and reciprocal contact entries in Firestore. */
class FirebaseContactRepository : ContactRepository {
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    override fun contacts(): Flow<List<Contact>> = callbackFlow {
        val listener = contactsOf(defaultFirebaseAuth.userId()).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                val contacts = snapshot.documents.mapNotNull { document ->
                    document.getString("name")?.let { Contact(document.id, it) }
                }
                trySend(contacts.sortedBy { it.name })
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun myContact(): Contact = loadOrCreateProfile(defaultFirebaseAuth.userId())

    override suspend fun connect(person: Contact) {
        val uid = defaultFirebaseAuth.userId()
        require(uid != person.userId)
        require(profile(person.userId).get(Source.SERVER).await().getString("name") == person.name)
        val me = loadOrCreateProfile(uid)
        firestore.batch()
            .set(contactsOf(uid).document(person.userId), mapOf("name" to person.name))
            .set(contactsOf(person.userId).document(uid), mapOf("name" to me.name))
            .commit()
            .await()
    }

    private fun profile(uid: String) = firestore.collection("users").document(uid)
    private fun contactsOf(uid: String) = profile(uid).collection("contacts")

    private suspend fun loadOrCreateProfile(uid: String): Contact {
        val document = profile(uid)
        return firestore.runTransaction { transaction ->
            val name = transaction.get(document).getString("name") ?: "Guest ${uid.take(6)}".also {
                transaction.set(document, mapOf("name" to it), SetOptions.merge())
            }
            Contact(uid, name)
        }.await()
    }
}
