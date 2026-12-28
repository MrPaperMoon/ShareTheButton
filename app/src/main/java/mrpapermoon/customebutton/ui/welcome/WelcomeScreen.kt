package mrpapermoon.customebutton.ui.welcome

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource
import mrpapermoon.customebutton.widget.shimmer

@Composable
internal fun WelcomeScreen(viewModel: WelcomeViewModel) {
    val state = viewModel.viewState.collectAsStateWithLifecycle()
    WelcomeScreen(state, viewModel)
}

@Composable
private fun WelcomeScreen(state: State<WelcomeViewState>, eventHandler: EventHandler) {
    Scaffold(
        snackbarHost = {
            ScreenSnackbarHost(state.value.error?.messageResource()) {
                eventHandler.onEvent(WelcomeEvent.ErrorShown)
            }
        },
    ) { padding ->
        WelcomeContent(state, eventHandler, Modifier.padding(padding))
    }
}

@Composable
private fun WelcomeContent(
    state: State<WelcomeViewState>,
    eventHandler: EventHandler,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.weight(1f))
        RoundedButton(
            text = stringResource(R.string.heart_mark),
            shape = MaterialTheme.shapes.extraLarge,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.welcome_tagline),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(2f))
        Column(
            modifier = Modifier.widthIn(max = 480.dp).padding(top = 32.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UnavailableSignIn(R.string.continue_google)
            UnavailableSignIn(R.string.continue_apple)
            GuestEnterButton(state) {
                eventHandler.onEvent(WelcomeEvent.SignIn(WelcomeEnterMode.GUEST))
            }
        }
    }
}

@Composable
private fun UnavailableSignIn(@StringRes label: Int) {
    OutlinedButton(
        onClick = {},
        enabled = false,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(stringResource(label), textAlign = TextAlign.Center)
    }
}

@Composable
private fun GuestEnterButton(state: State<WelcomeViewState>, onEnter: () -> Unit) {
    val viewState = state.value
    // The session observed by the root host controls when the welcome screen is removed.
    val busy = viewState.progress || viewState.entered
    Button(
        onClick = onEnter,
        enabled = !busy && WelcomeEnterMode.GUEST in viewState.enabledEnterModes,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .shimmer(enabled = busy, durationMillis = 650)
            .semantics {
                if (busy) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        Text(stringResource(if (busy) R.string.signing_in else R.string.skip), textAlign = TextAlign.Center)
    }
}

@PreviewLightDark
@Composable
private fun WelcomePreview() {
    STBTheme { WelcomeScreen(rememberUpdatedState(WelcomeViewState()), EventHandler) }
}

@PreviewLightDark
@Composable
private fun WelcomeProgressPreview() {
    STBTheme { WelcomeScreen(rememberUpdatedState(WelcomeViewState(progress = true)), EventHandler) }
}
