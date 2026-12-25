package mrpapermoon.customebutton.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.serialization.Serializable
import mrpapermoon.customebutton.navigation.utils.selectTab
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen

@Serializable
internal data object ContactsGraph : TabGraph

internal sealed interface ContactsRoute {
    @Serializable
    data object People : ContactsRoute

    @Serializable
    data object Invite : ContactsRoute
}

internal fun NavGraphBuilder.contactsGraph(
    controller: NavHostController,
    factory: ViewModelProvider.Factory,
    listModifier: Modifier,
) {
    navigation<ContactsGraph>(startDestination = ContactsRoute.People) {
        composable<ContactsRoute.People> {
            BackHandler(onBack = dropUnlessResumed { controller.selectTab(STBBottomNavigationTab.Home) })
            ContactListScreen(
                viewModel = viewModel(factory = factory),
                modifier = listModifier,
                onInvite = dropUnlessResumed { controller.navigate(ContactsRoute.Invite) },
            )
        }
        composable<ContactsRoute.Invite> {
            ShareContactScreen(
                viewModel = viewModel(factory = factory),
                onBack = dropUnlessResumed { controller.popBackStack() },
            )
        }
    }
}
