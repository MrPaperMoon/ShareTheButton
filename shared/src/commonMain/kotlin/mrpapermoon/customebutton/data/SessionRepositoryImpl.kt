package mrpapermoon.customebutton.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.retryWhen
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.SessionRepository

@Inject
class SessionRepositoryImpl(
    private val auth: AuthRepository,
    private val preferences: DataStore<Preferences>,
) : SessionRepository {
    private val registeredUid = stringPreferencesKey("registered_uid")

    private val savedSessions = preferences.data.retryWhen { cause, _ ->
        if (cause !is IOException) return@retryWhen false
        emit(emptyPreferences())
        delay(5_000)
        true
    }

    override fun activeUserIds() = combine(auth.userIds, savedSessions) { uid, stored ->
        uid?.takeIf { it == stored[registeredUid] }
    }.distinctUntilChanged()

    override suspend fun markRegistered(userId: String) {
        preferences.edit {
            check(auth.currentUser?.id == userId) { "Account changed during registration" }
            it[registeredUid] = userId
        }
    }
}
