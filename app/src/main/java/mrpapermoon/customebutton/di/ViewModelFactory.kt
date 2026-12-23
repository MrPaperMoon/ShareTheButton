package mrpapermoon.customebutton.di

import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import mrpapermoon.customebutton.ui.profile.ProfileViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel

/**
 * Creates Android ViewModels for the activity and its navigation destinations.
 *
 * The share destination supplies `buttonId` through Android saved state. Resolving it here
 * keeps the shared actor independent of the platform's navigation arguments.
 */
fun STBGraph.viewModelFactory() = viewModelFactory {
    initializer { stbViewModel }
    initializer { homeViewModel }
    initializer {
        ProfileViewModel(checkNotNull(this[ProfileViewModel.AccountId]), profileActor, notificationHistoryActor)
    }
    initializer { contactListViewModel }
    initializer { contactInviteViewModel }
    initializer { welcomeViewModel }
    initializer { createButtonViewModel }
    initializer {
        val buttonId = checkNotNull(createSavedStateHandle().get<String>("buttonId"))
        ShareButtonViewModel(shareButtonActorFactory.create(buttonId))
    }
}
