package mrpapermoon.customebutton.di

import mrpapermoon.customebutton.STBViewModel
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.profile.NotificationHistoryActor
import mrpapermoon.customebutton.ui.profile.ProfileActor
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel

/** Dependencies used by the Android ViewModel factory for each destination. */
interface STBGraph {
    val stbViewModel: STBViewModel
    val homeViewModel: HomeViewModel
    val notificationHistoryActor: NotificationHistoryActor
    val profileActor: ProfileActor
    val welcomeViewModel: WelcomeViewModel
    val contactListViewModel: ContactListViewModel
    val contactInviteViewModel: ContactInviteViewModel
    val createButtonViewModel: CreateButtonViewModel
    val shareButtonActorFactory: ShareButtonActor.Factory
}
