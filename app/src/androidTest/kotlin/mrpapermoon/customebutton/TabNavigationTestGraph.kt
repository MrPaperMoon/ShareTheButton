package mrpapermoon.customebutton

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import mrpapermoon.customebutton.di.STBGraph
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.PressButton
import mrpapermoon.customebutton.repository.NotificationHistoryRepository
import mrpapermoon.customebutton.repository.ProfileRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase

/** Exercises the production session, sign-in and destination reducers against test repositories. */
@DependencyGraph
internal interface TabNavigationTestGraph : STBGraph {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides auth: AuthRepository,
            @Provides session: SessionRepository,
            @Provides buttons: ButtonRepository,
            @Provides contacts: ContactRepository,
            @Provides history: NotificationHistoryRepository,
            @Provides profiles: ProfileRepository,
            @Provides qrGenerator: QrGenerator,
            @Provides clipboard: ClipboardRepository,
            @Provides shareInvitation: ShareInvitationUseCase,
            @Provides pressButton: PressButton,
        ): TabNavigationTestGraph
    }
}
