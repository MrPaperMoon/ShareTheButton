package mrpapermoon.customebutton

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import kotlinx.coroutines.Deferred
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.navigation.TabScreens
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.button.buttonViewModel
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.share.ShareButtonScreen

internal class AppTabScreens(
    private val tabs: TabViewModels,
    private val factory: ViewModelProvider.Factory,
    private val buttonFactory: ButtonViewModel.Factory,
) : TabScreens {
    @Composable
    override fun Buttons(navigation: Navigator, modifier: Modifier) {
        tabs.home.WithViewModel(modifier) { HomeScreen(it, navigation, modifier) }
    }

    @Composable
    override fun CreateButton(navigation: Navigator, owner: NavBackStackEntry) {
        CreateButtonScreen(buttonViewModel(owner, buttonFactory), navigation)
    }

    @Composable
    override fun ShareButton(navigation: Navigator, owner: NavBackStackEntry, route: ButtonRoute.Share) {
        ShareButtonScreen(buttonViewModel(owner, buttonFactory, route.buttonId), navigation)
    }

    @Composable
    override fun Contacts(navigation: Navigator, modifier: Modifier) {
        tabs.contacts.WithViewModel(modifier) { ContactListScreen(it, navigation, modifier) }
    }

    @Composable
    override fun InviteContact(navigation: Navigator) {
        ShareContactScreen(viewModel(factory = factory), navigation)
    }
}

@Composable
private fun <T : ViewModel> Deferred<T>.WithViewModel(
    modifier: Modifier,
    content: @Composable (T) -> Unit,
) {
    val model = produceState<T?>(null, this) { value = await() }.value
    if (model == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    content(model)
}
