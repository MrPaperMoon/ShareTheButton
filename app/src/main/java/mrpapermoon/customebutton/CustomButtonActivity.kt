package mrpapermoon.customebutton

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
import mrpapermoon.customebutton.widget.LocalSnackbarHostState

class CustomButtonActivity : ComponentActivity() {
    private val screenViewModelFactory by lazy {
        (application as ShareButtonApplication).graph.viewModelFactory()
    }
    private val sharedViewModel: SharedViewModel by viewModels { screenViewModelFactory }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val link = intent.dataString ?: return
        sharedViewModel.onEvent(DeepLinkReceived(link))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { sharedViewModel.viewState.value.isLoggedIn == null }
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val state by sharedViewModel.viewState.collectAsStateWithLifecycle()
            val host = remember { SnackbarHostState() }
            CustomeButtonTheme {
                CompositionLocalProvider(LocalSnackbarHostState provides host) {
                    state.isLoggedIn?.let { CustomeButtonNavigation(it, screenViewModelFactory) }
                }
            }
            LaunchedEffect(state.notice) {
                val message = state.notice?.message ?: return@LaunchedEffect
                host.showSnackbar(getString(message.resource()))
                sharedViewModel.onEvent(InvitationMessageShown)
            }
        }
    }
}

private fun InvitationMessage.resource() = when (this) {
    InvitationMessage.ContactAdded -> R.string.contact_added
    InvitationMessage.InvalidContact -> R.string.contact_invalid
    InvitationMessage.ServerError -> R.string.error_server
    InvitationMessage.ButtonAdded -> R.string.join_success
    InvitationMessage.InvalidButton -> R.string.join_invalid
    InvitationMessage.StateError -> R.string.error_state
}
