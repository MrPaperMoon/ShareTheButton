package mrpapermoon.customebutton.ui.contacts

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.Actor
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.InternalEvent
import mrpapermoon.customebutton.ui.reportFailure

/** Each accepted screen event produces one snapshot or one failure. */
@Inject
class ContactListActor(private val repository: ContactRepository) : Actor {
    override fun act(event: Event): Flow<InternalEvent> {
        if (event !is ContactListEvent) return emptyFlow()
        val request = flow<InternalEvent> {
            val people = repository.contacts()
            emit(ContactListInternalEvent.Loaded(people))
        }

        return request.catch { failure ->
            val uiError = failure.reportFailure { "Loading contacts failed" }
            emit(ContactListInternalEvent.Failed(uiError))
        }
    }
}
