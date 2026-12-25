package mrpapermoon.customebutton.ui.contacts

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure

/** A successful connection cancels any read that could still return the old list. */
@Inject
class ContactListActor(private val repository: ContactRepository) : Actor {
    private val refreshes = Channel<Unit>(Channel.CONFLATED)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun act(event: Event): Flow<InternalEvent> {
        return when (event) {
            ContactListEvent.Started -> merge(repository.contactChanges, refreshes.receiveAsFlow())
                .flatMapLatest { load() }
            ContactListEvent.Refresh -> flow { refreshes.send(Unit) }
            else -> emptyFlow()
        }
    }

    private fun load(): Flow<InternalEvent> {
        val request = flow<InternalEvent> {
            emit(ContactListInternalEvent.Loading)
            val people = repository.contacts()
            emit(ContactListInternalEvent.Loaded(people))
        }

        return request.catch { failure ->
            val uiError = failure.reportFailure { "Loading contacts failed" }
            emit(ContactListInternalEvent.Failed(uiError))
        }
    }
}
