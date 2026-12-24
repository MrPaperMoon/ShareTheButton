package mrpapermoon.customebutton

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider

/** Replaces the entire navigation state when the sign-in status changes. */
@Composable
fun STBNavigation(
    isLoggedIn: Boolean,
    factory: ViewModelProvider.Factory,
) = key(isLoggedIn) {
    Scaffold { padding ->
        MainTabs(
            isLoggedIn = isLoggedIn,
            factory = factory,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )
    }
}
