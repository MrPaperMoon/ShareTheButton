package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val navigation = LocalNavigationEventHandler.current
    HomeScreen(
        state = state,
        error = error,
        onErrorShown = { viewModel.onEvent(HomeEvent.ErrorShown) },
        onNavigate = { navigation.onNavigationEvent(NavigationEvent.NavigateTo(it)) },
    )
}

@Composable
private fun HomeScreen(
    state: HomeViewState,
    error: UiError?,
    onErrorShown: () -> Unit,
    onNavigate: (Screen.Page) -> Unit,
) {
    ListScaffold(
        title = R.string.my_buttons,
        subtitle = R.string.home_tagline,
        actionLabel = R.string.add_button,
        onAdd = { onNavigate(Screen.Create) },
        snackbarHost = { ScreenSnackbarHost(error?.messageResource(), onShown = onErrorShown) },
    ) { padding ->
        HomeScreenContent(
            buttons = state.buttons,
            onOpen = { onNavigate(Screen.Share(it)) },
            modifier = Modifier.padding(padding),
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeEmptyPreview() {
    STBTheme {
        HomeScreen(HomeViewState(), error = null, onErrorShown = {}, onNavigate = {})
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
                stringResource(R.string.example_action),
                stringResource(R.string.example_notification),
            ),
            SharedButton(
                "preview-hug",
                0xFF9DE0C3.toInt(),
                stringResource(R.string.example_hug_title),
                stringResource(R.string.example_hug_action),
                stringResource(R.string.example_hug_notification),
            ),
        )
        HomeScreen(HomeViewState(buttons), error = null, onErrorShown = {}, onNavigate = {})
    }
}
