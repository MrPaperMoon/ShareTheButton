package mrpapermoon.customebutton.ui.share

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource
import mrpapermoon.customebutton.widget.shimmer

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
    preview: @Composable () -> Unit,
) {
    val navigation = LocalNavigationEventHandler.current
    val shareTitle = stringResource(shareLabel)
    Scaffold(
        snackbarHost = {
            val feedback = when (effect) {
                InvitationEffect.OnCopyLink -> R.string.share_button_copied
                is InvitationEffect.Failure -> effect.error.messageResource()
                null -> null
            }
            ScreenSnackbarHost(feedback, effect) {
                eventHandler.onEvent(InvitationEvent.MessageShown)
            }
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
                        onClick = {
                            linkState.link?.let { eventHandler.onEvent(InvitationEvent.OnShareClick(it)) }
                        }
                    ) {
                        Icon(painterResource(R.drawable.ic_share_24), shareTitle)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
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
                    OutlinedButton(onClick = { eventHandler.onEvent(InvitationEvent.Retry) }) {
                        Text(stringResource(R.string.retry))
                    }
                }

                is InvitationLinkState.Ready -> {
                    val link = linkState.link

                    if (qr == null) {
                        Box(Modifier
                            .size(256.dp)
                            .shimmer())
                    } else {
                        ShareQrCode(qr, qrLabel, Modifier.size(256.dp))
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

}

@Composable
private fun ShareQrCode(qr: QrImage, label: Int, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, qr) {
        value = withContext(Dispatchers.Default) {
            Bitmap.createBitmap(qr.pixels, qr.width, qr.height, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
    val image = bitmap ?: return
    Image(
        bitmap = image,
        contentDescription = stringResource(label),
        modifier = modifier,
        filterQuality = FilterQuality.None
    )
}
