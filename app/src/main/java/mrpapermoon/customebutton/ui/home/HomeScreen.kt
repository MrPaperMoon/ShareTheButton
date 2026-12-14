package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
import mrpapermoon.customebutton.widget.ListScaffold
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state = viewModel.viewState.collectAsStateWithLifecycle()

    val error = viewModel.error.collectAsStateWithLifecycle()
    HomeScreen(state, error.value, viewModel)
}

@Composable
private fun HomeScreen(
    state: State<HomeViewState>,
    error: UiError? = null,
    eventHandler: EventHandler = EventHandler,
) {
    val navigationDispatcher = LocalNavigationEventHandler.current

    ListScaffold(
        title = R.string.my_buttons,
        subtitle = R.string.home_tagline,
        actionLabel = R.string.add_button,
        onAdd = { navigationDispatcher.onNavigationEvent(NavigationEvent.NavigateTo(Screen.Create)) },
        snackbarHost = {
            ScreenSnackbarHost(error?.messageResource()) { eventHandler.onEvent(HomeEvent.ErrorShown) }
        },
    ) { padding ->
        HomeScreenContent(modifier = Modifier.padding(padding), state = state)
    }
}

@Preview(
    name = "HomeEmpty Р вЂ™Р’В· Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeEmptyPreview() = HomeEmptyPreviewContent(darkTheme = false)

@Preview(
    name = "HomeEmpty Р вЂ™Р’В· Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeEmptyPreviewDark() = HomeEmptyPreviewContent(darkTheme = true)

@Composable
private fun HomeEmptyPreviewContent(darkTheme: Boolean) {
    CustomeButtonTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalNavigationEventHandler provides NavigationDispatcher {},
        ) {
            Surface(Modifier.fillMaxSize()) {
                HomeScreen(rememberUpdatedState(HomeViewState()))
            }
        }
    }
}

@Preview(
    name = "HomeWithButtons Р вЂ™Р’В· Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeWithButtonsPreview() = HomeWithButtonsPreviewContent(darkTheme = false)

@Preview(
    name = "HomeWithButtons Р вЂ™Р’В· Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun HomeWithButtonsPreviewDark() = HomeWithButtonsPreviewContent(darkTheme = true)

@Composable
private fun HomeWithButtonsPreviewContent(darkTheme: Boolean) {
    CustomeButtonTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalNavigationEventHandler provides NavigationDispatcher {},
        ) {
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
                HomeScreen(rememberUpdatedState(viewState))
            }
        }
    }
}
