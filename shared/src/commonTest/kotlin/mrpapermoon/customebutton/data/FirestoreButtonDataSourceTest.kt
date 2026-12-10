package mrpapermoon.customebutton.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.entity.SharedButton

class FirestoreButtonDataSourceTest {
    @Test
    fun creationWritesTheButtonAndOwnerIndexTogether() = runTest {
        val firestore = MemoryFirestore()
        val source = FirestoreButtonDataSource(firestore, OwnerAuth)
        val button = SharedButton("button", 0xFF9DE0C3.toInt(), "Title", "Action", "Notification")

        source.save(button)

        assertEquals(1, firestore.batches)
        assertEquals(mapOf("buttonId" to "button"), firestore.documents["users/owner/buttons/button"])
        assertEquals(
            mapOf(
                "ownerId" to "owner", "id" to "button", "color" to button.color.toLong(),
                "title" to "Title", "actionText" to "Action", "notificationText" to "Notification"
            ),
            firestore.documents["sharedButtons/button"]
        )
        assertEquals(button, source.fetch("button")?.toButton())
        assertEquals(listOf("button"), source.myButtonIds())
    }

    @Test
    fun missingOrIncompleteButtonReturnsNull() = runTest {
        val firestore = MemoryFirestore()
        val source = FirestoreButtonDataSource(firestore, OwnerAuth)
        assertNull(source.fetch("missing"))
        firestore.documents["users/owner/buttons/button"] = mapOf("buttonId" to "button")
        assertNull(source.fetch("button"))
        firestore.documents["sharedButtons/button"] = mapOf("id" to "button")
        assertNull(source.fetch("button"))
    }

    private object OwnerAuth : AuthFacade {
        override suspend fun userId(): String = "owner"
    }

    private class MemoryFirestore : FirestoreFacade {
        val documents = mutableMapOf<String, Map<String, Any>>()
        override suspend fun documentIds(collection: String) = documents.keys.filter { it.startsWith("$collection/") }.map { it.substringAfterLast("/") }
        var batches = 0
        override suspend fun writeBatch(documents: Map<String, Map<String, Any>>) {
            batches++
            this.documents.putAll(documents)
        }
        override suspend fun readDocument(path: String): Map<String, Any>? = documents[path]
    }
}
