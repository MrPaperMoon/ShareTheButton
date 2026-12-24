package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
    ScreenSnackbarHost(
        text = message?.let { stringResource(it) },
        delivery = delivery,
        onShown = onShown,
    )
}

/** Accepts formatted [text] when the message contains values from the screen. */
@Composable
internal fun ScreenSnackbarHost(
    text: String?,
    delivery: Any? = text,
    onShown: () -> Unit = {},
) {
    val host = LocalSnackbarHostState.current ?: remember { SnackbarHostState() }
    SnackbarHost(host)
    if (text != null) {
        LaunchedEffect(host, delivery, text) {
            host.showSnackbar(text)
            onShown()
        }
    }
}
