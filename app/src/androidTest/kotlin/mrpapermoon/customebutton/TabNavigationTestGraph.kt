package mrpapermoon.customebutton

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.flow.MutableStateFlow
import mrpapermoon.customebutton.data.database.ButtonEntity
import mrpapermoon.customebutton.data.database.toEntity
import mrpapermoon.customebutton.di.STBGraph
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.PressButton
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase

/** Exercises the production destination factory from the signed-in navigation root. */
@DependencyGraph
internal interface TabNavigationTestGraph : STBGraph {
    override val stbViewModel: STBViewModel
        get() = error("The test controls the session")

    override val welcomeViewModel: WelcomeViewModel
        get() = error("Unexpected sign-in")

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides buttons: ButtonRepository,
            @Provides contacts: ContactRepository,
            @Provides qrGenerator: QrGenerator,
            @Provides clipboard: ClipboardRepository,
            @Provides shareInvitation: ShareInvitationUseCase,
            @Provides pressButton: PressButton,
        ): TabNavigationTestGraph
    }
}

internal class TestContacts : ContactRepository {
    var people = emptyList<Contact>()
    var loads = 0
        private set

    override suspend fun contacts(): List<Contact> {
        loads++
        return people
    }

    override suspend fun myContact() = Contact("id", "Alex")
    override suspend fun connect(person: Contact) = error("Unexpected invitation")
}

internal class TestButtons : ButtonRepository {
    override val buttons = MutableStateFlow(emptyList<SharedButton>())
    override suspend fun load() = Unit
    override suspend fun get(id: String) = buttons.value.first { it.id == id }.toEntity()
    override suspend fun add(button: ButtonEntity) {
        buttons.value += button.toButton()
    }

    override suspend fun join(buttonId: String, buttonName: String) = error("Unexpected invitation")
}
