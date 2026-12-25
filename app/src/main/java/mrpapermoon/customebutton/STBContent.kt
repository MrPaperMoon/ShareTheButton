package mrpapermoon.customebutton

import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.navigation.MainTabs
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.welcome.WelcomeScreen
import mrpapermoon.customebutton.ui.welcome.WelcomeViewModel
import mrpapermoon.customebutton.widget.STBBottomNavigationBar

/** Sign-in and the tab host each release their ViewModels when the session changes. */
@Composable
internal fun STBContent(
    isLoggedIn: Boolean,
    factory: ViewModelProvider.Factory,
    buttonFactory: ButtonViewModel.Factory,
) {
    val owner = key(isLoggedIn) { rememberViewModelStoreOwner() }
    if (!isLoggedIn) {
        WelcomeScreen(viewModel<WelcomeViewModel>(viewModelStoreOwner = owner, factory = factory))
        return
    }

    val contentInsets = ScaffoldDefaults.contentWindowInsets
    val scope = rememberCoroutineScope()
    val tabs = remember(owner, factory, scope) { TabViewModels(owner, factory, scope) }
    LaunchedEffect(tabs) { tabs.preload() }

    val screens = remember(tabs, factory, buttonFactory) { AppTabScreens(tabs, factory, buttonFactory) }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        MainTabs(screens = screens, contentInsets = contentInsets) { selected, onSelect ->
            STBBottomNavigationBar(selected, onSelect)
        }
    }
}
