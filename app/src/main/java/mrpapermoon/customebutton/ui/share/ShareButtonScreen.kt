package mrpapermoon.customebutton.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.button.ButtonViewModel
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
internal fun ShareButtonScreen(viewModel: ButtonViewModel, navigation: Navigator) {
    val state by viewModel.invitationState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onEvent(InvitationEvent.Started) }
    if (state.effect == InvitationEffect.Close) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME, onEvent = navigation::back)
    }
    ShareButtonScreen(state, viewModel, onBack = navigation::back)
}

@Composable
private fun ShareButtonScreen(
    state: ShareButtonViewState,
    eventHandler: EventHandler,
    onBack: () -> Unit,
) {
    InvitationScreen(
        linkState = state.linkState,
        qr = state.qr,
        effect = state.effect,
        eventHandler = eventHandler,
        onBack = onBack,
        title = R.string.new_button,
        shareLabel = R.string.share_button,
        message = R.string.button_press_hint,
        qrLabel = R.string.share_button_qr,
    ) {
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

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ShareButtonPreview() {
    STBTheme {
        ShareButtonScreen(
            ShareButtonViewState(
                button = SharedButton(
                    "preview", 0xFFF4A7C1.toInt(),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_action),
                    stringResource(R.string.example_notification)
                ),
                linkState = InvitationLinkState.Ready(
                    "customebutton://join/123e4567-e89b-42d3-a456-426614174000?name=Preview"
                ),
            ),
            eventHandler = EventHandler,
            onBack = {},
        )
    }
}
