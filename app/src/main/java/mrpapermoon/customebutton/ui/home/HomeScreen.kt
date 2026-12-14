package mrpapermoon.customebutton.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen
import mrpapermoon.customebutton.entity.SharedButton
import mrpapermoon.customebutton.navigation.NavigationDispatcher
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.AppBarMedium
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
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

    Scaffold(
        snackbarHost = {
            ScreenSnackbarHost(error?.messageResource()) { eventHandler.onEvent(HomeEvent.ErrorShown) }
        },
        topBar = {
            ListAppBar(R.string.my_buttons, R.string.home_tagline) {
                IconButton(onClick = {
                    navigationDispatcher.onNavigationEvent(NavigationEvent.NavigateTo(Screen.Contacts))
                }) {
                    Icon(painterResource(R.drawable.contacts_24), stringResource(R.string.my_people))
                }
                Icon(
                    modifier = Modifier.padding(12.dp).size(24.dp),
                    painter = painterResource(R.drawable.round_qr_code_scanner_24),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = stringResource(R.string.scan_qr),
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navigationDispatcher.onNavigationEvent(NavigationEvent.NavigateTo(Screen.Create)) },
            ) {
                Icon(painterResource(R.drawable.baseline_add_24), stringResource(R.string.add_button))
            }
        }
    ) { padding ->
        HomeScreenContent(modifier = Modifier.padding(padding), state = state)
    }
}

@Composable
internal fun ListAppBar(
    title: Int,
    subtitle: Int,
    back: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        back?.invoke()
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(title),
                style = AppBarMedium.TitleFont,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(subtitle),
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = AppBarMedium.SubtitleFont,
            )
        }
        actions()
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
