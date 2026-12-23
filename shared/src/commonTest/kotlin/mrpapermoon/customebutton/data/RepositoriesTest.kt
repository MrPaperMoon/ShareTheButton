package mrpapermoon.customebutton.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.FakeAuth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class RepositoriesTest {
    @Test
    fun onlyRegisteredAccountCanRestoreSession() = runTest {
        val auth = FakeAuth()
        val dataStore = MemoryPreferences()
        val repository = SessionRepositoryImpl(auth, dataStore)
        val uid = auth.signInAnonymously().id
        assertNull(repository.activeUserIds().first())
        dataStore.failWrites = true
        assertFailsWith<IllegalStateException> { repository.markRegistered(uid) }
        assertNull(repository.activeUserIds().first())
        dataStore.failWrites = false
        repository.markRegistered(uid)
        assertEquals(uid, SessionRepositoryImpl(auth, dataStore).activeUserIds().first())

        auth.signInWithGoogle("credential")
        assertNull(repository.activeUserIds().first())
        assertFailsWith<IllegalStateException> { repository.markRegistered(uid) }
        auth.signOut()
        assertNull(repository.activeUserIds().first())
    }

    private class MemoryPreferences : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        var failWrites = false

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            check(!failWrites)
            return transform(data.value).also { data.value = it }
        }
    }
}
