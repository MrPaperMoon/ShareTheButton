package mrpapermoon.customebutton.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
internal fun ShareButtonScreen(viewModel: ShareButtonViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val navigation = LocalNavigationEventHandler.current
    ShareButtonScreen(state, viewModel) {
        navigation.onNavigationEvent(NavigationEvent.PopBackStack)
    }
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
        title = R.string.share_button,
        message = R.string.button_press_hint,
        qrLabel = R.string.share_button_qr,
        onBack = onBack,
    ) {
        val button = state.button ?: return@InvitationScreen
        val color = Color(button.color)
        Box(
            modifier = Modifier.clip(CircleShape).clickable(
                enabled = state.canPress,
                role = Role.Button,
                onClick = dropUnlessResumed { eventHandler.onEvent(ShareButtonEvent.Press) },
            ),
        ) {
            RoundedButton(text = button.actionText, containerColor = color)
            if (state.isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.matchParentSize().padding(4.dp),
                    color = color.contentColor,
                    strokeWidth = 3.dp,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ShareButtonPreview() {
    STBTheme {
        val id = "123e4567-e89b-42d3-a456-426614174000"
        ShareButtonScreen(
            state = ShareButtonViewState(
                button = SharedButton(
                    id,
                    0xFFF4A7C1.toInt(),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_action),
                    stringResource(R.string.example_notification),
                ),
                linkState = InvitationLinkState.Ready("customebutton://join/$id?name=Preview"),
            ),
            eventHandler = EventHandler,
            onBack = {},
        )
    }
}
