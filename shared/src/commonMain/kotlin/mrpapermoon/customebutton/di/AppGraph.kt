package mrpapermoon.customebutton.di

import mrpapermoon.customebutton.SharedViewModel
import mrpapermoon.customebutton.ui.contacts.ContactInviteViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.create.CreateButtonViewModel
import mrpapermoon.customebutton.ui.home.HomeViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel

interface AppGraph {
    val sharedViewModel: SharedViewModel
    val homeViewModel: HomeViewModel
    val welcomeViewModel: WelcomeViewModel
    val contactListViewModel: ContactListViewModel
    val contactInviteViewModel: ContactInviteViewModel
    val createButtonViewModel: CreateButtonViewModel
    val shareButtonViewModelFactory: ShareButtonViewModel.Factory
}
