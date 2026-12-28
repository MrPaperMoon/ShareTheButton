package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun HomeScreen(
    viewModel: HomeViewModel,
    navigation: Navigator,
    modifier: Modifier = Modifier,
) {
    val state = viewModel.viewState.collectAsStateWithLifecycle()
    val error = viewModel.error.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        error = error,
        eventHandler = viewModel,
        onCreateButton = { navigation.open(ButtonRoute.Create) },
        onShareButton = { id -> navigation.open(ButtonRoute.Share(id)) },
        modifier = modifier,
    )
}

@Composable
private fun HomeScreen(
    state: State<HomeViewState>,
    onCreateButton: () -> Unit,
    onShareButton: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: State<UiError?> = rememberUpdatedState(null),
    eventHandler: EventHandler = EventHandler,
) {
    ListScaffold(
        title = R.string.my_buttons,
        subtitle = R.string.home_tagline,
        actionLabel = R.string.add_button,
        onAdd = onCreateButton,
        modifier = modifier,
        snackbarHost = {
            ScreenSnackbarHost(error.value?.messageResource()) { eventHandler.onEvent(HomeEvent.ErrorShown) }
        },
    ) { padding ->
        HomeScreenContent(
            state = state,
            onShareButton = onShareButton,
            modifier = Modifier.padding(padding),
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeEmptyPreview() {
    STBTheme {
        HomeScreen(rememberUpdatedState(HomeViewState()), onCreateButton = {}, onShareButton = {})
    }
}

@PreviewLightDark
@Composable
private fun HomeWithButtonsPreview() {
    STBTheme {
        val buttons = listOf(
            SharedButton(
                "preview-miss",
                0xFFF4A7C1.toInt(),
                stringResource(R.string.example_title),
                stringResource(R.string.example_title),
                stringResource(R.string.example_notification),
            ),
            SharedButton(
                "preview-hug",
                0xFF9DE0C3.toInt(),
                stringResource(R.string.example_hug_title),
                stringResource(R.string.example_hug_title),
                stringResource(R.string.example_hug_notification),
            ),
        )
        HomeScreen(rememberUpdatedState(HomeViewState(buttons)), onCreateButton = {}, onShareButton = {})
    }
}
