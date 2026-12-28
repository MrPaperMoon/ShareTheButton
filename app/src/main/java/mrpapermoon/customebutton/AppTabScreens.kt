package mrpapermoon.customebutton

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Deferred
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.navigation.TabScreens
import mrpapermoon.customebutton.ui.contacts.ContactListScreen
import mrpapermoon.customebutton.ui.contacts.ShareContactScreen
import mrpapermoon.customebutton.ui.create.ButtonReviewScreen
import mrpapermoon.customebutton.ui.create.CreateButtonScreen
import mrpapermoon.customebutton.ui.home.HomeScreen
import mrpapermoon.customebutton.ui.notification.ButtonNotificationScreen
import mrpapermoon.customebutton.ui.notification.ButtonNotificationViewModel
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.share.ShareButtonScreen
import mrpapermoon.customebutton.ui.share.ShareButtonViewModel

internal class AppTabScreens(
    private val tabs: TabViewModels,
    private val factory: ViewModelProvider.Factory,
    private val shareFactory: ShareButtonActor.Factory,
    private val contactId: String,
) : TabScreens {
    @Composable
    override fun Buttons(navigation: Navigator, modifier: Modifier) {
        tabs.home.WithViewModel(modifier) { HomeScreen(it, navigation, modifier) }
    }

    @Composable
    override fun CreateButton(navigation: Navigator) {
        CreateButtonScreen(viewModel(factory = factory), navigation)
    }

    @Composable
    override fun ReviewButton(navigation: Navigator, editor: ViewModelStoreOwner, buttonGraph: ViewModelStoreOwner) {
        ButtonReviewScreen(
            viewModel = viewModel(viewModelStoreOwner = editor, factory = factory),
            onBack = navigation::back,
        ) { button ->
            val route = ButtonRoute.Share(button.id)
            invitationModel(buttonGraph, route, button)
            navigation.open(route, replace = ButtonRoute.Create)
        }
    }

    @Composable
    override fun ShareButton(navigation: Navigator, owner: ViewModelStoreOwner, route: ButtonRoute.Share) {
        val model = remember(owner, route) { invitationModel(owner, route) }
        ShareButtonScreen(model, navigation)
    }

    @Composable
    override fun Contacts(navigation: Navigator, modifier: Modifier) {
        tabs.contacts.WithViewModel(modifier) { ContactListScreen(it, navigation, modifier) }
    }

    @Composable
    override fun InviteContact(navigation: Navigator) {
        ShareContactScreen(viewModel(factory = factory), navigation)
    }

    @Composable
    override fun Notification(navigation: Navigator, pressId: String, snapshot: String?) {
        val press = remember(pressId, snapshot, contactId) {
            snapshot?.let(ButtonPress::decode)?.takeIf { it.id == pressId && it.recipientId == contactId }
        }
        if (press == null) {
            // Only the active entry may dismiss itself, never a newer notification.
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME, onEvent = navigation::back)
            return
        }
        val model = viewModel { ButtonNotificationViewModel(press) }
        ButtonNotificationScreen(model, onBack = navigation::back)
    }

    /** Prepare the invitation with the PUT result before removing the form and review. */
    private fun invitationModel(
        owner: ViewModelStoreOwner,
        route: ButtonRoute.Share,
        published: SharedButton? = null,
    ): ShareButtonViewModel {
        val factory = viewModelFactory {
            initializer { ShareButtonViewModel(shareFactory.create(route.buttonId, published)) }
        }
        return ViewModelProvider.create(owner, factory)[route.buttonId, ShareButtonViewModel::class]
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
