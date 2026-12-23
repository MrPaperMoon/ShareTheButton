package mrpapermoon.customebutton.ui.create

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.CreatorScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ButtonReviewScreen(viewModel: CreateButtonViewModel) {
    val draft by viewModel.draftState.collectAsStateWithLifecycle()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val navigation = LocalNavigationEventHandler.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    BackHandler(enabled = !state.enabled) { /* Keep the pending save attached to this flow. */ }
    LaunchedEffect(state.createdButtonId, lifecycle) {
        val id = state.createdButtonId ?: return@LaunchedEffect
        lifecycle.withResumed {
            navigation.onNavigationEvent(NavigationEvent.ButtonCreated(id))
        }
    }

    ButtonReview(
        draft = draft.forReview(),
        state = state,
        eventHandler = viewModel,
        onBack = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) },
    )
}

@Composable
private fun ButtonReview(
    draft: ButtonUiState,
    state: CreateButtonViewState,
    eventHandler: EventHandler,
    onBack: () -> Unit,
) {
    CreatorScaffold(
        title = R.string.creator_review,
        navigationIcon = R.drawable.baseline_chevron_left_24,
        navigationLabel = R.string.back,
        action = R.string.create,
        actionColor = Color(draft.color),
        enabled = state.enabled,
        saving = state.isSaving,
        onNavigateUp = onBack,
        onAction = { eventHandler.onEvent(CreateButtonEvent.Save) },
        snackbarHost = {
            val message = when (val error = state.error) {
                null -> null
                UiError.Input -> draft.inputMessage()
                else -> stringResource(error.messageResource())
            }
            ScreenSnackbarHost(text = message) { eventHandler.onEvent(CreateButtonEvent.DismissError) }
        },
    ) {
        ButtonPreview(draft)
    }
}

@Composable
private fun ButtonUiState.inputMessage(): String {
    val (label, limit) = when {
        hasEmptyFields -> return stringResource(R.string.creator_complete_text)
        title.length > BUTTON_LIMIT -> R.string.button_name to BUTTON_LIMIT
        actionText.length > BUTTON_LIMIT -> R.string.action_name to BUTTON_LIMIT
        notificationText.length > NOTIFICATION_LIMIT -> R.string.notification_text to NOTIFICATION_LIMIT
        else -> return stringResource(R.string.error_input)
    }
    return stringResource(R.string.creator_too_long, stringResource(label), limit)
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
            state = CreateButtonViewState(),
            eventHandler = EventHandler,
            onBack = {},
        )
    }
}
