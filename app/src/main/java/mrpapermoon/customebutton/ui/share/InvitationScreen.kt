package mrpapermoon.customebutton.ui.share

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.widget.BackTopAppBar
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource
import mrpapermoon.customebutton.widget.shimmer

@Composable
internal fun InvitationScreen(
    linkState: InvitationLinkState,
    qr: QrImage?,
    effect: InvitationEffect?,
    eventHandler: EventHandler,
    onBack: () -> Unit,
    @StringRes title: Int,
    @StringRes shareLabel: Int,
    @StringRes message: Int?,
    @StringRes qrLabel: Int,
    preview: @Composable () -> Unit,
) {
    val shareTitle = stringResource(shareLabel)
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val spacing = if (landscape) 8.dp else 24.dp
    Scaffold(
        bottomBar = {
            val feedback = when (effect) {
                InvitationEffect.OnCopyLink -> R.string.share_button_copied
                is InvitationEffect.PressSent -> R.string.button_press_sent
                is InvitationEffect.Failure -> effect.error.messageResource()
                InvitationEffect.Close, null -> null
            }
            Box(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                ScreenSnackbarHost(feedback, effect) {
                    eventHandler.onEvent(InvitationEvent.MessageShown)
                }
            }
        },
        topBar = {
            BackTopAppBar(title = title, onBack = onBack) {
                IconButton(
                    enabled = linkState is InvitationLinkState.Ready,
                    onClick = {
                        linkState.link?.let { eventHandler.onEvent(InvitationEvent.OnShareClick(it)) }
                    }
                ) {
                    Icon(painterResource(R.drawable.ic_share_24), shareTitle)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = spacing),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            preview()
            if (message != null) {
                Text(
                    stringResource(message),
                    style = if (landscape) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
            }
            when (linkState) {
                InvitationLinkState.Initial, InvitationLinkState.Loading -> {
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
