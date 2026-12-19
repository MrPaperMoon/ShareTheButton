package mrpapermoon.customebutton

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import mrpapermoon.customebutton.di.STBGraph
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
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
