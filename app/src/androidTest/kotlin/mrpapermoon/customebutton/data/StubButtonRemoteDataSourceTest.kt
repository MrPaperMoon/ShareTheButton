package mrpapermoon.customebutton.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mrpapermoon.customebutton.entity.SharedButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class StubButtonRemoteDataSourceTest {
    @Test
    fun openingEncodedLinkAddsTheRemoteButtonToRoom() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as mrpapermoon.customebutton.ShareButtonApplication
        val id = UUID.randomUUID().toString()
        val button = SharedButton(id, -1, "Я &+?#", "Tap", "Hello")
        val remote = openRemoteDatabase(app)
        try {
            remote.buttons().upsert(RemoteButtonEntity(id, -1, button.title, "Tap", "Hello", isOwned = false))
        } finally {
            remote.close()
        }
        assertNull(app.graph.buttonRepository.get(id))
        val uri = android.net.Uri.parse("customebutton://join/$id?name=%D0%AF%20%26%2B%3F%23")
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
            .setPackage(app.packageName)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            kotlinx.coroutines.withTimeout(10_000) {
                while (app.graph.buttonRepository.get(id) == null) kotlinx.coroutines.delay(50)
            }
            assertEquals(button, app.graph.buttonRepository.get(id)?.toButton())
            assertEquals(false, app.graph.buttonRepository.get(id)?.isOwned)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun resolvesButtonsAfterReopeningDatabase() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "remote-stub-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder<StubButtonDatabase>(context, dbName).build()
        val button = SharedButton("button-id", 0xA0123456.toInt(), "Title", "Action", "Notification")

        try {
            val writer = open()
            try {
                val source = StubButtonRemoteDataSource(writer.buttons())
                assertNull(source.fetch("unknown-id"))
                source.save(button)
                source.save(button.copy(title = "Updated"))
            } finally {
                writer.close()
            }

            val reader = open()
            try {
                val source = StubButtonRemoteDataSource(reader.buttons())
                assertEquals(button.copy(title = "Updated"), source.fetch(button.id)?.toButton())
                assertEquals(listOf(button.id), source.myButtonIds())
            } finally {
                reader.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
