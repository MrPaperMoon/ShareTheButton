package mrpapermoon.customebutton.data

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.entity.SharedButton

class FirestoreButtonDataSource(
    private val firestore: FirestoreFacade,
    private val auth: AuthFacade,
) : ButtonRemoteDataSource {
    private val authMutex = Mutex()
    private suspend fun uid() = authMutex.withLock { auth.userId() }
    private fun index(uid: String) = "users/$uid/buttons"

    private suspend fun <T> request(block: suspend () -> T): T = try {
        withTimeout(30_000) { block() }
    } catch (error: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        throw RemoteDataException("Firestore request timed out", error)
    }

    override suspend fun save(button: SharedButton) = request {
        val uid = uid()
        firestore.writeBatch(mapOf(
            "sharedButtons/${button.id}" to mapOf(
                "id" to button.id, "ownerId" to uid, "title" to button.title,
                "color" to button.color.toLong(), "actionText" to button.actionText,
                "notificationText" to button.notificationText,
            ),
            "${index(uid)}/${button.id}" to mapOf("buttonId" to button.id),
        ))
    }

    override suspend fun myButtonIds() = request { firestore.documentIds(index(uid())) }

    override suspend fun addToMyButtons(buttonId: String) = request {
        firestore.writeBatch(mapOf("${index(uid())}/$buttonId" to mapOf("buttonId" to buttonId)))
    }

    override suspend fun fetch(buttonId: String): ButtonEntity? = request {
        val uid = uid()
        val data = firestore.readDocument("sharedButtons/$buttonId") ?: return@request null
        val owner = data["ownerId"] as? String ?: return@request null
        if (data["id"] != buttonId) return@request null
        ButtonEntity(
            buttonId, (data["color"] as? Number)?.toInt() ?: return@request null,
            data["title"] as? String ?: return@request null,
            data["actionText"] as? String ?: return@request null,
            data["notificationText"] as? String ?: return@request null,
            isOwned = owner == uid,
        )
    }
}
