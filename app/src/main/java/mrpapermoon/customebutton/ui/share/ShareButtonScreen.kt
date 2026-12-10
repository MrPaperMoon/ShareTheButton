package mrpapermoon.customebutton.ui.share

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.CustomeButtonTheme
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
fun ShareButtonScreen(viewModel: ShareButtonViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    ShareButtonScreen(state, viewModel)
}

@Composable
private fun ShareButtonScreen(
    state: ShareButtonViewState,
    eventHandler: EventHandler,
) {
    InvitationScreen(
        linkState = state.linkState, qr = state.qr, effect = state.effect,
        eventHandler = eventHandler, title = R.string.new_button, shareLabel = R.string.share_button,
        message = R.string.share_button_success, qrLabel = R.string.share_button_qr,
        errorLabel = R.string.share_button_error,
    ) {
        RoundedButton(text = state.button.actionText, containerColor = Color(state.button.color))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InvitationScreen(
    linkState: InvitationLinkState,
    qr: QrImage?,
    effect: InvitationEffect?,
    eventHandler: EventHandler,
    title: Int,
    shareLabel: Int,
    message: Int,
    qrLabel: Int,
    errorLabel: Int,
    preview: @Composable () -> Unit,
) {
    val navigation = LocalNavigationEventHandler.current
    val shareTitle = stringResource(shareLabel)
    val shareButtonCopied = stringResource(R.string.share_button_copied)
    val snackbarHostState = remember { SnackbarHostState() }
    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    IconButton(onClick = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) }) {
                        Icon(
                            painterResource(R.drawable.baseline_chevron_left_24),
                            stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        enabled = linkState is InvitationLinkState.Ready,
                        onClick = { linkState.link?.let { eventHandler.onEvent(InvitationEvent.OnShareClick(it)) } }
                    ) {
                        Icon(painterResource(R.drawable.ic_share_24), shareTitle)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            preview()
            Text(
                stringResource(message),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            when (linkState) {
                InvitationLinkState.Loading -> {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.share_button_loading))
                }

                InvitationLinkState.Failed -> {
                    Text(
                        stringResource(errorLabel),
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = { eventHandler.onEvent(InvitationEvent.Retry) }) {
                        Text(stringResource(R.string.retry))
                    }
                }

                is InvitationLinkState.Ready -> {
                    val link = linkState.link

                    if (qr != null) {
                        ShareQrCode(qr, qrLabel)
                    }
                    val linkTitle = stringResource(R.string.share_button_link)
                    OutlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = linkTitle, role = Role.Button) {
                                eventHandler.onEvent(InvitationEvent.OnCopyClick(link))
                            },
                        value = link,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(linkTitle) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            eventHandler.onEvent(InvitationEvent.OnCopyClick(link))
                        }
                    ) { Text(stringResource(R.string.share_button_copy)) }
                }
            }
        }
    }

    LaunchedEffect(effect) {
        when (effect) {
            InvitationEffect.OnCopyLink -> {
                snackbarHostState.showSnackbar(shareButtonCopied)
            }

            null -> {}
        }
    }
}

@Composable
private fun ShareQrCode(qr: QrImage, label: Int) {
    val bitmap by produceState<ImageBitmap?>(null, qr) {
        value = withContext(Dispatchers.Default) {
            Bitmap.createBitmap(qr.pixels, qr.width, qr.height, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
    val image = bitmap ?: return
    Image(
        bitmap = image,
        contentDescription = stringResource(label),
        modifier = Modifier.size(256.dp),
        filterQuality = FilterQuality.None
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ShareButtonPreview() {
    CustomeButtonTheme {
        ShareButtonScreen(
            ShareButtonViewState(
                button = mrpapermoon.customebutton.entity.SharedButton(
                    "preview", 0xFFF4A7C1.toInt(),
                    stringResource(R.string.example_title),
                    stringResource(R.string.example_action),
                    stringResource(R.string.example_notification)
                ),
                linkState = InvitationLinkState.Ready("customebutton://join/123e4567-e89b-42d3-a456-426614174000?name=Preview")
            ),
            eventHandler = EventHandler
        )
    }
}
