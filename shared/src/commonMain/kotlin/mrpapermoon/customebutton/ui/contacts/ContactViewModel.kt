package mrpapermoon.customebutton.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.domain.InvitationLinks
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.reportFailure
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationLinkState
import mrpapermoon.customebutton.ui.stickToEvent
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

sealed interface ContactListState {
    data object Loading : ContactListState
    /** @property people Contacts visible to the active user. */
    data class Ready(val people: List<Contact>) : ContactListState
    /** @property error Reason the contact list cannot be displayed. */
    data class Failed(val error: UiError) : ContactListState
}

@Inject
class ContactListViewModel(private val repository: ContactRepository) : ViewModel(), EventHandler {
    private val attempt = MutableStateFlow(0)

    /** Current contact list or a retryable loading failure. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val viewState = attempt.flatMapLatest {
        repository.contacts()
            .map<List<Contact>, ContactListState> { ContactListState.Ready(it) }
            .onStart { emit(ContactListState.Loading) }
            .catch { error ->
                emit(ContactListState.Failed(error.reportFailure("Loading contacts failed")))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactListState.Loading)

    override fun onEvent(event: Event) {
        stickToEvent<ContactListEvent>(event)
        if (event == ContactListEvent.Retry && viewState.value is ContactListState.Failed) {
            attempt.value += 1
        }
    }
}

sealed interface ContactListEvent : Event {
    data object Retry : ContactListEvent
}

/**
 * @property person Profile being shared.
 * @property linkState Availability of the invitation.
 * @property qr Prepared QR image.
 * @property effect Pending snackbar feedback.
 */
data class ContactInviteState(
    val person: Contact? = null,
    val linkState: InvitationLinkState = InvitationLinkState.Loading,
    val qr: QrImage? = null,
    val effect: InvitationEffect? = null,
)

@Inject
class ContactInviteViewModel(
    private val repository: ContactRepository,
    private val qrGenerator: QrGenerator,
    private val clipboard: ClipboardRepository,
    private val shareInvitation: ShareInvitationUseCase,
) : ViewModel(), EventHandler {
    /** Invitation content and feedback for the latest user action. */
    val viewState: StateFlow<ContactInviteState>
        field = MutableStateFlow(ContactInviteState())

    init {
        viewModelScope.launch { prepare() }
    }

    override fun onEvent(event: Event) {
        stickToEvent<InvitationEvent>(event)
        dispatch(event)
    }

    private fun dispatch(event: Event) {
        val previous = viewState.value
        val next = previous.reduce(event)
        viewState.value = next
        when (event) {
            InvitationEvent.Retry -> if (next != previous) viewModelScope.launch { prepare() }
            InvitationEvent.OnCopyClick -> next.linkState.link?.let { link ->
                runCatchingExceptions { clipboard.copy(link) }
                    .onSuccess { dispatch(LinkCopied) }
                    .onFailure { dispatch(ActionFailed(it.reportFailure("Copying invitation failed"))) }
            }
            InvitationEvent.OnShareClick -> next.linkState.link?.let { link ->
                viewModelScope.launch {
                    runCatchingExceptions { shareInvitation(link) }
                        .onFailure { dispatch(ActionFailed(it.reportFailure("Sharing invitation failed"))) }
                }
            }
        }
    }

    private suspend fun prepare() {
        val result = runCatchingExceptions {
            val person = repository.myContact()
            val link = InvitationLinks.connect(person.userId, person.name)
            Prepared(person, link, qrGenerator.generate(link))
        }.getOrElse { error ->
            PreparationFailed(error.reportFailure("Preparing contact invitation failed"))
        }
        dispatch(result)
    }

    private data class Prepared(val person: Contact, val link: String, val qr: QrImage) : Event
    private data class PreparationFailed(val error: UiError) : Event
    private data class ActionFailed(val error: UiError) : Event
    private data object LinkCopied : Event

    private fun ContactInviteState.reduce(event: Event): ContactInviteState = when (event) {
        InvitationEvent.Retry -> if (linkState == InvitationLinkState.Failed) ContactInviteState() else this
        is Prepared -> ContactInviteState(event.person, InvitationLinkState.Ready(event.link), event.qr)
        is PreparationFailed -> copy(
            linkState = InvitationLinkState.Failed,
            effect = InvitationEffect.Failure(event.error),
        )
        is ActionFailed -> copy(effect = InvitationEffect.Failure(event.error))
        LinkCopied -> copy(effect = InvitationEffect.OnCopyLink)
        InvitationEvent.MessageShown -> copy(effect = null)
        else -> this
    }
}
