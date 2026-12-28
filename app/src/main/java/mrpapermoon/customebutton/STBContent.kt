package mrpapermoon.customebutton

import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.navigation.MainTabs
import mrpapermoon.customebutton.navigation.NotificationRequest
import mrpapermoon.customebutton.ui.share.ShareButtonActor
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.STBBottomNavigationBar

/** The activity keys this host by account, including its view models and restored tab stacks. */
@Composable
internal fun STBContent(
    state: STBState,
    factory: ViewModelProvider.Factory,
    shareFactory: ShareButtonActor.Factory,
    onNotificationHandled: (String) -> Unit,
) {
    val owner = rememberViewModelStoreOwner()
    val account = state.account
    if (account == null) {
        WelcomeScreen(viewModel<WelcomeViewModel>(viewModelStoreOwner = owner, factory = factory))
        return
    }

    val contentInsets = ScaffoldDefaults.contentWindowInsets
    val scope = rememberCoroutineScope()
    val tabs = remember(owner, factory, scope) { TabViewModels(owner, factory, scope) }
    LaunchedEffect(tabs) { tabs.preload() }

    val screens = remember(tabs, factory, shareFactory, account) {
        AppTabScreens(tabs, factory, shareFactory, account.contactId)
    }
    val notification = remember(state.pendingPress) {
        state.pendingPress?.let { NotificationRequest(it.id, it.encode()) }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        MainTabs(
            screens = screens,
            contentInsets = contentInsets,
            notification = notification,
            onNotificationHandled = onNotificationHandled,
        ) { selected, onSelect ->
            STBBottomNavigationBar(selected, onSelect)
        }
    }
}
