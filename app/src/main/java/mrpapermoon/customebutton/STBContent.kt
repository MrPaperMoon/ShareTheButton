package mrpapermoon.customebutton

import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import mrpapermoon.customebutton.di.TabViewModels
import mrpapermoon.customebutton.di.preloadTabs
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
    if (!isLoggedIn) {
        val owner = rememberViewModelStoreOwner()
        WelcomeScreen(viewModel<WelcomeViewModel>(viewModelStoreOwner = owner, factory = factory))
        return
    }

    // Subscribe before preload so the restored list is measured with its window insets.
    val contentInsets = ScaffoldDefaults.contentWindowInsets
    val owner = rememberViewModelStoreOwner()
    val tabs by produceState<TabViewModels?>(null, owner, factory) {
        value = owner.preloadTabs(factory)
    }
    val ready = tabs ?: return
    val screens = remember(ready, factory, buttonFactory) { AppTabScreens(ready, factory, buttonFactory) }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        MainTabs(screens = screens, contentInsets = contentInsets) { selected, onSelect ->
            STBBottomNavigationBar(selected, onSelect)
        }
    }
}
