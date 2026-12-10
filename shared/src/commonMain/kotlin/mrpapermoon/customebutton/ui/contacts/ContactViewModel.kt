package mrpapermoon.customebutton.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.ui.Event
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.share.InvitationEffect
import mrpapermoon.customebutton.ui.share.InvitationEvent
import mrpapermoon.customebutton.ui.share.InvitationLinkState
import mrpapermoon.customebutton.ui.share.invitationLink
import mrpapermoon.customebutton.ui.stickToEvent
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase

sealed interface ContactListState {
    data object Loading : ContactListState
    data class Ready(val people: List<Contact>) : ContactListState
    data object Failed : ContactListState
}

@Inject
class ContactListViewModel(private val repository: ContactRepository) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val viewState = attempt.flatMapLatest {
        repository.contacts()
            .map<List<Contact>, ContactListState> { ContactListState.Ready(it) }
            .onStart { emit(ContactListState.Loading) }
            .catch { error ->
                logNonFatal(error) { "Could not load contacts" }
                emit(ContactListState.Failed)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactListState.Loading)

    fun retry() {
        attempt.update { it + 1 }
    }
}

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
    val viewState: StateFlow<ContactInviteState>
        field = MutableStateFlow(ContactInviteState())

    init {
        prepare()
    }

    private fun prepare() {
        viewState.value = ContactInviteState()
        viewModelScope.launch {
            try {
                val person = repository.myContact()
                val link = invitationLink("connect", person.userId, person.name)
                val qr = qrGenerator.generate(link)
                viewState.value = ContactInviteState(person, InvitationLinkState.Ready(link), qr)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logNonFatal(error) { "Could not prepare contact invitation" }
                viewState.update { it.copy(linkState = InvitationLinkState.Failed) }
            }
        }
    }

    override fun onEvent(event: Event) {
        stickToEvent<InvitationEvent>(event)
        when (event) {
            InvitationEvent.Retry -> if (viewState.value.linkState == InvitationLinkState.Failed) prepare()
            is InvitationEvent.OnShareClick -> viewModelScope.launch { shareInvitation(event.link) }
            is InvitationEvent.OnCopyClick -> {
                clipboard.copy(event.link)
                viewState.update { it.copy(effect = InvitationEffect.OnCopyLink) }
            }
        }
    }
}
