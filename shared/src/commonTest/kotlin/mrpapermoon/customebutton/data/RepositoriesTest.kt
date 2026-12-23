package mrpapermoon.customebutton.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import mrpapermoon.customebutton.FakeAuth
import mrpapermoon.customebutton.repository.RegisteredAccount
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
        assertNull(repository.activeAccounts().first())
        dataStore.failWrites = true
        assertFailsWith<IllegalStateException> { repository.markRegistered(uid, "public") }
        assertNull(repository.activeAccounts().first())
        dataStore.failWrites = false
        repository.markRegistered(uid, "public")
        assertEquals(RegisteredAccount(uid, "public"), SessionRepositoryImpl(auth, dataStore).activeAccounts().first())

        auth.signInWithGoogle("credential")
        assertNull(repository.activeAccounts().first())
        assertFailsWith<IllegalStateException> { repository.markRegistered(uid, "public") }
        auth.signOut()
        assertNull(repository.activeAccounts().first())
    }

    @Test
    fun interruptedSessionReadRecoversWithoutPublishingAnUnverifiedUser() = runTest {
        val auth = FakeAuth()
        val uid = auth.signInAnonymously().id
        val storage = MemoryPreferences()
        SessionRepositoryImpl(auth, storage).markRegistered(uid, "public")
        var reads = 0
        val unstable = object : DataStore<Preferences> by storage {
            override val data = flow {
                if (++reads == 1) throw IOException("Storage unavailable")
                emit(storage.data.value)
            }
        }
        val session = SessionRepositoryImpl(auth, unstable)
        assertEquals(listOf(null, RegisteredAccount(uid, "public")), session.activeAccounts().take(2).toList())
    }
}

internal class MemoryPreferences : DataStore<Preferences> {
    override val data = MutableStateFlow(emptyPreferences())
    var failWrites = false

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        check(!failWrites)
        return transform(data.value).also { data.value = it }
    }
}
