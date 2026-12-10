package mrpapermoon.customebutton

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.repository.Contact
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
import kotlin.uuid.Uuid

/**
 * Hosts the Android Compose application.
 *
 * The Activity holds the splash screen while its startup ViewModel reads local guest
 * state. It mounts the Android navigation host using the factory built from
 * [ShareButtonApplication]'s application graph.
 */
class CustomButtonActivity : ComponentActivity() {
    private val screenViewModelFactory by lazy {
        (application as ShareButtonApplication).graph.viewModelFactory()
    }
    private val sharedViewModel: SharedViewModel by viewModels { screenViewModelFactory }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openInvitation(intent)
    }

    private fun openInvitation(intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != "customebutton") return
        val isContact = when (uri.authority) {
            "connect" -> true
            "join" -> false
            else -> return
        }
        val invalidInvitation = if (isContact) R.string.contact_invalid else R.string.join_invalid
        val id = uri.pathSegments.singleOrNull()
        val name = uri.getQueryParameters("name").singleOrNull()
        if (id.isNullOrBlank() || '/' in id || id == "." || id == ".." ||
            (!isContact && Uuid.parseOrNull(id)?.toString() != id) || name.isNullOrBlank()
        ) {
            Toast.makeText(this, invalidInvitation, Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val message = try {
                val graph = (application as ShareButtonApplication).graph
                if (isContact) {
                    graph.contactRepository.connect(Contact(id, name))
                    R.string.contact_added
                } else {
                    graph.buttonRepository.join(id, name)
                    R.string.join_success
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                invalidInvitation
            } catch (error: Exception) {
                if (isContact) R.string.contact_error else R.string.join_failed
            }
            if (this@CustomButtonActivity.intent === intent) setIntent(Intent(intent).setData(null))
            Toast.makeText(this@CustomButtonActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Installs the splash screen and mounts the Android UI after the local session is available.
     *
     * @param savedInstanceState State from a prior Activity instance, if present.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { sharedViewModel.isLoggedIn.value == null }
        openInvitation(intent)
        enableEdgeToEdge()
        setContent {
            CustomeButtonTheme {
                val isLoggedIn = sharedViewModel.isLoggedIn.collectAsState(null)
                isLoggedIn.value?.also { isLoggedIn ->
                    CustomeButtonNavigation(isLoggedIn, screenViewModelFactory)
                }
            }
        }
    }
}
