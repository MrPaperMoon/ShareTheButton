package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.UiError

internal val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState?> { null }

@StringRes
internal fun UiError.messageResource(): Int = when (this) {
    UiError.Server -> R.string.error_server
    UiError.Input -> R.string.error_input
    UiError.State -> R.string.error_state
}

@Composable
internal fun ScreenSnackbarHost(
    @StringRes message: Int?,
    delivery: Any? = message,
    onShown: () -> Unit = {},
) {
    val host = LocalSnackbarHostState.current ?: remember { SnackbarHostState() }
    SnackbarHost(host)
    if (message != null) {
        val text = stringResource(message)
        LaunchedEffect(host, delivery) {
            host.showSnackbar(text)
            onShown()
        }
    }
}
