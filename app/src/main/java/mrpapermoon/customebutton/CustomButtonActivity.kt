package mrpapermoon.customebutton

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import mrpapermoon.customebutton.di.viewModelFactory
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme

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
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != "customebutton" || uri.authority != "join") return
        val id = uri.pathSegments.singleOrNull()
        val name = uri.getQueryParameters("name").singleOrNull()
        if (id == null || Uuid.parseOrNull(id)?.toString() != id || name.isNullOrBlank()) {
            Toast.makeText(this, R.string.join_invalid, Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val message = try {
                (application as ShareButtonApplication).graph.buttonRepository.join(id, name)
                R.string.join_success
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                R.string.join_invalid
            } catch (error: Exception) {
                R.string.join_failed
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
