package mrpapermoon.customebutton.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.LocalSnackbarHostState
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.shimmer

@Composable
fun ShareButtonScreen(viewModel: ShareButtonViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val host = LocalSnackbarHostState.current
    if (host != null && !state.isSending) {
        val sent = stringResource(R.string.button_press_sent)
        LaunchedEffect(viewModel, host, sent) {
            viewModel.pressConfirmations.collectLatest { host.showSnackbar(sent) }
        }
    }
    ShareButtonScreen(state, viewModel)
}

@Composable
private fun ShareButtonScreen(
    state: ShareButtonViewState,
    eventHandler: EventHandler,
) {
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = state.effect,
        eventHandler = eventHandler,
        title = R.string.new_button,
        shareLabel = R.string.share_button,
        message = R.string.button_press_hint,
        qrLabel = R.string.share_button_qr,
    ) {
        if (state.isSending) {
            RoundedButton(
                text = "",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .shimmer(durationMillis = 650)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
            )
        } else {
            RoundedButton(
                text = state.button.actionText,
                containerColor = Color(state.button.color),
                modifier = Modifier.clickable(
                    enabled = state.canPress,
                    role = Role.Button,
                    onClick = { eventHandler.onEvent(ShareButtonEvent.Press) },
                ),
            )
        }
    }
}

@Preview(name = "Ready", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ShareButtonPreview() = ShareButtonPreview(isSending = false)

@Preview(name = "Sending", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SendingButtonPreview() = ShareButtonPreview(isSending = true)

@Composable
private fun ShareButtonPreview(isSending: Boolean) {
    STBTheme {
        CompositionLocalProvider(LocalNavigationEventHandler provides NavigationDispatcher {}) {
            ShareButtonScreen(
                state = ShareButtonViewState(
                    button = SharedButton(
                        id = "preview",
                        color = 0xFFF4A7C1.toInt(),
                        title = stringResource(R.string.example_title),
                        actionText = stringResource(R.string.example_action),
                        notificationText = stringResource(R.string.example_notification),
                    ),
                    linkState = InvitationLinkState.Ready(
                        "customebutton://join/123e4567-e89b-42d3-a456-426614174000?name=Preview",
                    ),
                    isSending = isSending,
                ),
                eventHandler = EventHandler,
            )
        }
    }
}
