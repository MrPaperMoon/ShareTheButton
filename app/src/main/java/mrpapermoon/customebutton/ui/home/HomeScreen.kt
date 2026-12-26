package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
        error = error.value,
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
    error: UiError? = null,
    eventHandler: EventHandler = EventHandler,
) {
    ListScaffold(
        title = R.string.my_buttons,
        subtitle = R.string.home_tagline,
        actionLabel = R.string.add_button,
        onAdd = onCreateButton,
        modifier = modifier,
        snackbarHost = {
            ScreenSnackbarHost(error?.messageResource()) { eventHandler.onEvent(HomeEvent.ErrorShown) }
        },
    ) { padding ->
        HomeScreenContent(
            state = state,
            onShareButton = onShareButton,
            modifier = Modifier.padding(padding),
        )
    }
}

@Preview(
    name = "HomeEmpty · Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeEmptyPreview() = HomeEmptyPreviewContent(darkTheme = false)

@Preview(
    name = "HomeEmpty · Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeEmptyPreviewDark() = HomeEmptyPreviewContent(darkTheme = true)

@Composable
private fun HomeEmptyPreviewContent(darkTheme: Boolean) {
    STBTheme(darkTheme = darkTheme) {
        Surface(Modifier.fillMaxSize()) {
            HomeScreen(rememberUpdatedState(HomeViewState()), onCreateButton = {}, onShareButton = {})
        }
    }
}

@Preview(
    name = "HomeWithButtons · Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeWithButtonsPreview() = HomeWithButtonsPreviewContent(darkTheme = false)

@Preview(
    name = "HomeWithButtons · Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeWithButtonsPreviewDark() = HomeWithButtonsPreviewContent(darkTheme = true)

@Composable
private fun HomeWithButtonsPreviewContent(darkTheme: Boolean) {
    STBTheme(darkTheme = darkTheme) {
        val viewState = HomeViewState(
            buttons = listOf(
                SharedButton(
                    "preview-miss",
                    0xFFF4A7C1.toInt(),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_action),
                    stringResource(R.string.example_notification)
                ),
                SharedButton(
                    "preview-hug",
                    0xFF9DE0C3.toInt(),
                    stringResource(R.string.example_hug_title),
                    stringResource(R.string.example_hug_action),
                    stringResource(R.string.example_hug_notification)
                )
            )
        )
        Surface(Modifier.fillMaxSize()) {
            HomeScreen(rememberUpdatedState(viewState), onCreateButton = {}, onShareButton = {})
        }
    }
}
