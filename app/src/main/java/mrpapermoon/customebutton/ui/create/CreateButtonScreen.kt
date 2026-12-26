package mrpapermoon.customebutton.ui.create

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.create.draft.CreateButtonDraft
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun CreateButtonScreen(
    viewModel: CreateButtonViewModel,
    onClose: () -> Unit,
    onOpenInvitation: (SharedButton) -> Unit,
) {
    val effect = viewModel.effect.collectAsStateWithLifecycle().value
    if (effect is CreateButtonEffect.OpenInvitation) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            onOpenInvitation(effect.button)
        }
    }

    CreateButtonScreen(
        viewState = viewModel.viewState.collectAsStateWithLifecycle(),
        draftState = viewModel.draftState.collectAsStateWithLifecycle(),
        error = (effect as? CreateButtonEffect.ShowError)?.error,
        eventHandler = viewModel,
        onClose = onClose,
    )
}

@Composable
private fun CreateButtonScreen(
    viewState: State<CreateButtonViewState>,
    draftState: State<ButtonUiState>,
    error: UiError?,
    eventHandler: EventHandler,
    onClose: () -> Unit,
) {
    BackHandler(enabled = viewState.value.canGoBack) {
        eventHandler.onEvent(CreateButtonEvent.Previous)
    }
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CreateButtonTopBar(
                viewState = viewState,
                draftState = draftState,
                eventHandler = eventHandler,
                onClose = onClose,
            )
        },
        bottomBar = {
            CreateButtonActionButton(viewState, draftState, eventHandler)
        },
        snackbarHost = {
            val message = if (error == UiError.Input && draftState.value.hasEmptyFields) {
                R.string.creator_complete_text
            } else {
                error?.messageResource()
            }
            ScreenSnackbarHost(message) {
                eventHandler.onEvent(CreateButtonEvent.DismissError)
            }
        }
    ) { padding ->
        CreateButtonContent(viewState, draftState, padding, eventHandler)
    }
}

@Composable
private fun CreateButtonContent(
    viewState: State<CreateButtonViewState>,
    draftState: State<ButtonUiState>,
    paddingValues: PaddingValues,
    eventHandler: EventHandler,
) {
    val viewState = viewState.value
    val step = viewState.step

    Crossfade(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .consumeWindowInsets(paddingValues)
            .padding(vertical = 2.dp),
        targetState = step,
        animationSpec = tween(easing = LinearOutSlowInEasing)
    ) { currentStep ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                propagateMinConstraints = true,
            ) {
                CreateButtonDrawer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp),
                    step = currentStep,
                    eventHandler = eventHandler,
                )
                CreateButtonDraft(
                    modifier = Modifier.padding(8.dp),
                    step = currentStep,
                    enabled = viewState.enabled,
                    state = draftState,
                    eventHandler = eventHandler,
                )
            }
        }
    }
}

@Preview(
    name = "Creator - Color",
    widthDp = 390,
    heightDp = 844,
    showBackground = true
)
@Composable
private fun CreatorColorPreview() = CreatorPreview(CreateButtonStep.Color)

@Preview(
    name = "Creator - Color Dark",
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun CreatorColorDarkPreview() = CreatorPreview(CreateButtonStep.Color, darkTheme = true)

@Preview(
    name = "Creator - Text",
    widthDp = 390,
    heightDp = 844,
    showBackground = true
)
@Composable
private fun CreatorTextPreview() = CreatorPreview(CreateButtonStep.Text)

@Preview(
    name = "Creator - Confirm",
    widthDp = 390,
    heightDp = 844,
    showBackground = true
)
@Preview(
    name = "Creator - Compact",
    widthDp = 320,
    heightDp = 568,
    showBackground = true
)
@Composable
private fun CreatorConfirmPreview() = CreatorPreview(CreateButtonStep.Confirm)

@Composable
private fun CreatorPreview(step: CreateButtonStep, darkTheme: Boolean = false) {
    val buttonUiState = ButtonUiState(
        0xFFF4A7C1.toInt(),
        stringResource(R.string.example_title),
        stringResource(R.string.example_action),
        stringResource(R.string.example_notification)
    )
    val initial = CreateButtonViewState(step = step)
    STBTheme(darkTheme = darkTheme) {
        CreateButtonScreen(
            viewState = rememberUpdatedState(initial),
            draftState = rememberUpdatedState(buttonUiState),
            error = null,
            eventHandler = EventHandler,
            onClose = {},
        )
    }
}
