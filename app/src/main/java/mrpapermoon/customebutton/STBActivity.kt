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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.push.NotificationPermission
import mrpapermoon.customebutton.push.buttonNotificationTap
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.LocalSnackbarHostState

class STBActivity : ComponentActivity() {
    private val graph by lazy { STBApplication.graph(this) }
    private val screenViewModelFactory by lazy { graph.viewModelFactory() }
    private val stbViewModel: STBViewModel by viewModels { screenViewModelFactory }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        intent.buttonNotificationTap()?.let {
            stbViewModel.onEvent(it)
            return
        }
        if (intent.action != Intent.ACTION_VIEW) return
        val link = intent.dataString ?: return
        stbViewModel.onEvent(DeepLinkReceived(link))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !stbViewModel.viewState.value.restored }
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val state by stbViewModel.viewState.collectAsStateWithLifecycle()
            val host = remember { SnackbarHostState() }
            STBTheme {
                CompositionLocalProvider(LocalSnackbarHostState provides host) {
                    if (state.restored) {
                        NotificationPermission(state.account, graph.buttonNotifications)
                        key(state.account?.contactId) {
                            STBContent(
                                state = state,
                                factory = screenViewModelFactory,
                                shareFactory = graph.shareButtonActorFactory,
                                onNotificationHandled = { stbViewModel.onEvent(STBEvent.NotificationHandled(it)) },
                            )
                        }
                    }
                }
            }
            LaunchedEffect(state.notice) {
                val message = state.notice?.message ?: return@LaunchedEffect
                host.showSnackbar(getString(message.resource()))
                stbViewModel.onEvent(InvitationMessageShown)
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
