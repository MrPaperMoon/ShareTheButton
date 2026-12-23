package mrpapermoon.customebutton.data

import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.data.database.ButtonDatabase
import mrpapermoon.customebutton.data.database.buildButtonDatabase
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.entity.SharedButton
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ButtonRepositoryRoomTest {
    @Test
    fun migrationPreservesLegacyButtons() = runTest {
        val path = Files.createTempDirectory("legacy-buttons").resolve("buttons.db")
        try {
            androidx.sqlite.driver.bundled.BundledSQLiteDriver().open(path.toString()).use { db ->
                db.prepare("CREATE TABLE buttons (id TEXT NOT NULL PRIMARY KEY, color INTEGER NOT NULL, title TEXT NOT NULL, actionText TEXT NOT NULL, notificationText TEXT NOT NULL, isOwned INTEGER NOT NULL, shareToken TEXT)").use { it.step() }
                db.prepare("INSERT INTO buttons VALUES ('legacy', -1, 'Title', 'Tap', 'Message', 0, 'old')").use { it.step() }
                db.prepare("PRAGMA user_version = 1").use { it.step() }
            }
            val migrated = buildButtonDatabase(Room.databaseBuilder<ButtonDatabase>(path.toString()))
            try {
                assertEquals(SharedButton("legacy", -1, "Title", "Tap", "Message").toEntity(isOwned = false), migrated.buttons().find("legacy"))
            } finally {
                migrated.close()
            }
        } finally {
            path.parent.toFile().deleteRecursively()
        }
    }

    @Test
    fun persistsButtonsAfterReopening() = runTest {
        val path = Files.createTempDirectory("button-room-test").resolve("buttons.db")
        fun database() = buildButtonDatabase(Room.databaseBuilder<ButtonDatabase>(path.toString()))
        var db = database()
        try {
            var repository = ButtonRepositoryImpl(db.buttons(), FakeRemote())
            assertTrue(repository.buttons.first().isEmpty())
            val saved = button("new").copy(notificationText = "Line\n\"Quote\" \\ ♡", icon = ButtonIcon.Heart)
            repository.add(saved.toEntity())
            val expected = repository.buttons.first()
            assertEquals(0xFF9DE0C3.toInt(), db.buttons().find("new")?.color)
            assertEquals(0xFF9DE0C3.toInt(), expected.single().color)
            db.close()
            db = database()
            repository = ButtonRepositoryImpl(db.buttons(), FakeRemote())
            assertEquals(expected, repository.buttons.first())
            assertEquals(ButtonIcon.Heart, repository.buttons.first().single().icon)
            assertEquals(1, repository.buttons.first().size)
        } finally {
            db.close()
            path.parent.toFile().deleteRecursively()
        }
    }

    @Test
    fun concurrentAddsKeepAllRowsAndDuplicateDoesNotOverwrite() = runTest {
        val db = memoryDatabase()
        try {
            val repository = ButtonRepositoryImpl(db.buttons(), FakeRemote())
            (1..20).map { async(Dispatchers.Default) { repository.add(button(it.toString()).toEntity()) } }.awaitAll()
            assertEquals(20, repository.buttons.first().size)
            assertFails { repository.add(button("1").copy(title = "Overwrite").toEntity()) }
            assertEquals("Hello", db.buttons().find("1")?.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun joinChecksNameBeforeMembershipAndSurvivesRetries() = runTest {
        val db = memoryDatabase()
        try {
            val remote = FakeRemote()
            val original = button("same-id")
            remote.save(original)
            val repository = ButtonRepositoryImpl(db.buttons(), remote)
            assertFailsWith<IllegalArgumentException> { repository.join(original.id, "wrong") }
            assertTrue(remote.members.isEmpty())
            assertTrue(repository.buttons.first().isEmpty())
            repeat(2) { assertEquals(original, repository.join(original.id, original.title)) }
            assertEquals(setOf(original.id), remote.members)
            assertEquals(listOf(original), repository.buttons.first())
        } finally {
            db.close()
        }
    }

    private fun memoryDatabase(): ButtonDatabase =
        buildButtonDatabase(Room.inMemoryDatabaseBuilder<ButtonDatabase>())

    private fun button(id: String) = SharedButton(id, 0xFF9DE0C3.toInt(), "Hello", "SOS", "Hi!")

    private class FakeRemote : ButtonRemoteDataSource {
        val values = mutableMapOf<String, SharedButton>()
        val members = mutableSetOf<String>()
        override suspend fun save(button: SharedButton) { values[button.id] = button }
        override suspend fun addToMyButtons(buttonId: String) { members += buttonId }
        override suspend fun myButtonIds() = members.toList()
        override suspend fun fetch(buttonId: String) = values[buttonId]?.toEntity(isOwned = false)
    }
}
