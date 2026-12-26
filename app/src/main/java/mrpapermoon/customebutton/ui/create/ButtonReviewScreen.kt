package mrpapermoon.customebutton.ui.create

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.CreatorScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ButtonReviewScreen(
    viewModel: CreateButtonViewModel,
    onBack: () -> Unit,
    onOpenInvitation: (SharedButton) -> Unit,
) {
    val draft by viewModel.draftState.collectAsStateWithLifecycle()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val effect = viewModel.effect.collectAsStateWithLifecycle().value

    BackHandler(enabled = !state.enabled) { /* Keep the pending save attached to this flow. */ }
    if (effect is CreateButtonEffect.OpenInvitation) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            onOpenInvitation(effect.button)
        }
    }

    ButtonReview(
        draft = draft.forReview(),
        enabled = state.enabled,
        error = (effect as? CreateButtonEffect.ShowError)?.error,
        eventHandler = viewModel,
        onBack = onBack,
    )
}

@Composable
private fun ButtonReview(
    draft: ButtonUiState,
    enabled: Boolean,
    error: UiError?,
    eventHandler: EventHandler,
    onBack: () -> Unit,
) {
    CreatorScaffold(
        title = R.string.creator_review,
        navigationIcon = R.drawable.baseline_chevron_left_24,
        navigationLabel = R.string.back,
        action = R.string.create,
        actionColor = Color(draft.color),
        enabled = enabled,
        onNavigateUp = onBack,
        onAction = { eventHandler.onEvent(CreateButtonEvent.Save) },
        snackbarHost = {
            val message = if (error == UiError.Input && draft.hasEmptyFields) {
                R.string.creator_complete_text
            } else {
                error?.messageResource()
            }
            ScreenSnackbarHost(message) { eventHandler.onEvent(CreateButtonEvent.DismissError) }
        },
    ) {
        ButtonPreview(draft)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ButtonReviewPreview() {
    STBTheme {
        ButtonReview(
            draft = ButtonUiState(
                title = stringResource(R.string.example_title),
                actionText = stringResource(R.string.example_action),
                notificationText = stringResource(R.string.example_notification),
            ),
            enabled = true,
            error = null,
            eventHandler = EventHandler,
            onBack = {},
        )
    }
}
