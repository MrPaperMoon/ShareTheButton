package mrpapermoon.customebutton.widget

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.ui.theme.contentColor

private val CreatorMaxWidth = 560.dp
private val MinHeightForFixedBars = 240.dp

/** The primary action scrolls with the content when [pinAction] is false or space is limited. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreatorScaffold(
    @StringRes title: Int,
    @DrawableRes navigationIcon: Int,
    @StringRes navigationLabel: Int,
    @StringRes action: Int,
    actionColor: Color,
    onNavigateUp: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    saving: Boolean = false,
    actionEnabled: Boolean = true,
    pinAction: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    CreatorLayout(
        modifier = modifier,
        pinAction = pinAction,
        appBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    IconButton(onClick = dropUnlessResumed(block = onNavigateUp), enabled = !saving) {
                        Icon(painterResource(navigationIcon), stringResource(navigationLabel))
                    }
                },
            )
        },
        primaryAction = { CreatorAction(action, actionColor, actionEnabled, saving, onAction) },
        snackbarHost = snackbarHost,
        content = content,
    )
}

@Composable
private fun CreatorLayout(
    modifier: Modifier,
    pinAction: Boolean,
    appBar: @Composable () -> Unit,
    primaryAction: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        // A landscape keyboard can leave less room than the two bars together.
        val scrollBars = maxHeight < MinHeightForFixedBars
        val scrollAction = !pinAction || scrollBars
        Scaffold(
            topBar = { if (!scrollBars) appBar() },
            bottomBar = { if (!scrollAction) primaryAction() },
            snackbarHost = snackbarHost,
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (scrollBars) appBar()
                Box(
                    modifier = Modifier
                        .widthIn(max = CreatorMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    content()
                }
                if (scrollAction) primaryAction()
            }
        }
    }
}

@Composable
private fun CreatorAction(
    @StringRes action: Int,
    color: Color,
    enabled: Boolean,
    saving: Boolean,
    onAction: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Button(
            onClick = dropUnlessResumed(block = onAction),
            enabled = enabled && !saving,
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = color.contentColor),
            modifier = Modifier
                .widthIn(max = CreatorMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .heightIn(min = 52.dp),
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(end = 12.dp).size(20.dp),
                    color = LocalContentColor.current,
                    strokeWidth = 2.dp,
                )
            }
            Text(stringResource(action))
        }
    }
}
