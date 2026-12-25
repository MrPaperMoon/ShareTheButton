package mrpapermoon.customebutton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.navigation.TabScreens
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.share.ButtonSelection
import mrpapermoon.customebutton.ui.share.ShareButtonScreen

internal class AppTabScreens(
    private val tabs: TabViewModels,
    private val factory: ViewModelProvider.Factory,
    private val buttonFactory: ButtonViewModel.Factory,
) : TabScreens {
    @Composable
    override fun Buttons(navigation: Navigator, modifier: Modifier) {
        HomeScreen(tabs.home, navigation, modifier)
    }

    @Composable
    override fun CreateButton(navigation: Navigator, owner: NavBackStackEntry) {
        CreateButtonScreen(buttonViewModel(owner), navigation)
    }

    @Composable
    override fun ShareButton(navigation: Navigator, owner: NavBackStackEntry, route: ButtonRoute.Share) {
        ShareButtonScreen(buttonViewModel(owner, route.buttonId), navigation)
    }

    @Composable
    override fun Contacts(navigation: Navigator, modifier: Modifier) {
        ContactListScreen(tabs.contacts, navigation, modifier)
    }

    @Composable
    override fun InviteContact(navigation: Navigator) {
        ShareContactScreen(viewModel(factory = factory), navigation)
    }

    @Composable
    private fun buttonViewModel(owner: NavBackStackEntry, buttonId: String? = null): ButtonViewModel {
        val button = viewModel<ButtonViewModel>(viewModelStoreOwner = owner) {
            buttonFactory.create(buttonId?.let(ButtonSelection::Existing))
        }
        SideEffect { button.attach(owner.savedStateRegistry) }
        return button
    }
}
