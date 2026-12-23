package mrpapermoon.customebutton.ui.share

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.qr.QrImage
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.UiError
import mrpapermoon.customebutton.widget.InvitationLink
import mrpapermoon.customebutton.widget.InvitationQrCode
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.messageResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InvitationScreen(
    linkState: InvitationLinkState,
    qr: QrImage?,
    effect: InvitationEffect?,
    eventHandler: EventHandler,
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes qrLabel: Int,
    onBack: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val titleText = stringResource(title)
    val link = linkState.link
    Scaffold(
        snackbarHost = {
            // Preparation failures stay next to Retry. Action feedback is transient.
            InvitationFeedback(effect.takeIf { link != null }, eventHandler)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = titleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 1.15.em,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 16.sp,
                            maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = dropUnlessResumed(block = onBack)) {
                        Icon(painterResource(R.drawable.baseline_chevron_left_24), stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(
                        enabled = link != null,
                        onClick = dropUnlessResumed {
                            if (link != null) eventHandler.onEvent(InvitationEvent.OnShareClick(link))
                        },
                    ) {
                        Icon(painterResource(R.drawable.ic_share_24), titleText)
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = if (link == null) Alignment.Center else Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                when (linkState) {
                    InvitationLinkState.Loading -> {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.share_button_loading), textAlign = TextAlign.Center)
                    }
                    InvitationLinkState.Failed -> {
                        val error = (effect as? InvitationEffect.Failure)?.error ?: UiError.Server
                        Text(stringResource(error.messageResource()), textAlign = TextAlign.Center)
                        OutlinedButton(onClick = { eventHandler.onEvent(InvitationEvent.Retry) }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                    is InvitationLinkState.Ready -> {
                        preview()
                        Text(
                            text = stringResource(message),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        InvitationQrCode(qr, qrLabel)
                        InvitationLink(linkState.link) {
                            eventHandler.onEvent(InvitationEvent.OnCopyClick(linkState.link))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvitationFeedback(effect: InvitationEffect?, eventHandler: EventHandler) {
    val message = when (effect) {
        InvitationEffect.OnCopyLink -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android already displays a clipboard overlay for this copy.
                LaunchedEffect(effect) { eventHandler.onEvent(InvitationEvent.MessageShown) }
                null
            } else {
                R.string.share_button_copied
            }
        }
        is InvitationEffect.Failure -> effect.error.messageResource()
        null -> null
    }
    ScreenSnackbarHost(message, effect) { eventHandler.onEvent(InvitationEvent.MessageShown) }
}
