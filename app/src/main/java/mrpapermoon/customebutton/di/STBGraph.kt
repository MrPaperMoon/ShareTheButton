package mrpapermoon.customebutton.di

import mrpapermoon.customebutton.STBViewModel
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel

/** Dependencies used by the Android ViewModel factory for each destination. */
interface STBGraph {
    val stbViewModel: STBViewModel
    val homeViewModel: HomeViewModel
    val welcomeViewModel: WelcomeViewModel
    val contactListViewModel: ContactListViewModel
    val contactInviteViewModel: ContactInviteViewModel
    val buttonViewModelFactory: ButtonViewModel.Factory
}
