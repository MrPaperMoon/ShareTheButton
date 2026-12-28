package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource

/**
 * Shows [message] and calls [onShown] after the snackbar closes.
 *
 * A distinct [delivery] lets the same message appear again. Cancelling the effect
 * before the snackbar closes leaves the message unacknowledged.
 */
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
            host.showSnackbar(ScreenMessage(text, delivery))
            onShown()
        }
    }
}

/** Match the active occurrence, even if a different queued message has the same translation. */
@Composable
internal fun isSnackbarVisible(delivery: Any): Boolean {
    val active = LocalSnackbarHostState.current?.currentSnackbarData?.visuals as? ScreenMessage
    return active?.delivery === delivery
}

private class ScreenMessage(override val message: String, val delivery: Any?) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}
