package mrpapermoon.customebutton.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.isSnackbarVisible
import mrpapermoon.customebutton.widget.shimmer

@Composable
internal fun ShareButtonScreen(viewModel: ShareButtonViewModel, navigation: Navigator) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val effect = viewModel.effect.collectAsStateWithLifecycle().value
    if (effect == InvitationEffect.Close) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME, onEvent = navigation::back)
    }
    // A confirmation queued behind an invitation notice must survive rotation until it is visible.
    if (effect is InvitationEffect.PressSent && isSnackbarVisible(effect)) {
        DisposableEffect(viewModel, effect) {
            onDispose {
                if (viewModel.effect.value === effect) viewModel.onEvent(InvitationEvent.MessageShown)
            }
        }
    }
    ShareButtonScreen(state, effect, viewModel, onBack = navigation::back)
}

@Composable
private fun ShareButtonScreen(
    state: ShareButtonViewState,
    effect: InvitationEffect?,
    eventHandler: EventHandler,
    onBack: () -> Unit,
) {
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = effect,
        eventHandler = eventHandler,
        onBack = onBack,
        title = R.string.new_button,
        shareLabel = R.string.share_button,
        message = when {
            !state.button.isStub -> R.string.button_press_hint
            state.linkState == InvitationLinkState.Failed -> R.string.button_load_failed
            else -> null
        },
        qrLabel = R.string.share_button_qr,
    ) {
        if (state.button.isStub) return@InvitationScreen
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
                text = state.button.title,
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
        ShareButtonScreen(
            ShareButtonViewState(
                button = SharedButton(
                    "preview", 0xFFF4A7C1.toInt(),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_notification)
                ),
                linkState = InvitationLinkState.Ready(
                    "customebutton://join/123e4567-e89b-42d3-a456-426614174000?name=Preview"
                ),
                isSending = isSending,
            ),
            effect = null,
            eventHandler = EventHandler,
            onBack = {},
        )
    }
}
