package mrpapermoon.customebutton.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.navigationViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ContactListViewModel
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen

@Serializable
internal data object ContactsGraph : TabGraph

internal sealed interface ContactsRoute : TabRoute {
    @Serializable
    data object People : ContactsRoute

    @Serializable
    data object Invite : ContactsRoute
}

internal fun NavGraphBuilder.contactsGraph(
    controller: NavHostController,
    factory: ViewModelProvider.Factory,
    contacts: ContactListViewModel,
    listModifier: Modifier,
) {
    navigation<ContactsGraph>(startDestination = ContactsRoute.People) {
        composable<ContactsRoute.People> { entry ->
            val navigation = controller.navigationViewModel(entry)
            BackHandler { navigation.backFromContacts(entry.id) }
            ContactListScreen(
                viewModel = contacts,
                modifier = listModifier,
                onInvite = { navigation.inviteContact(entry.id) },
            )
        }
        composable<ContactsRoute.Invite> { entry ->
            val navigation = controller.navigationViewModel(entry)
            ShareContactScreen(
                viewModel = viewModel(factory = factory),
                onBack = { navigation.back(entry.id) },
            )
        }
    }
}
