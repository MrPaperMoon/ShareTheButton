package mrpapermoon.customebutton.widget

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.MaterialTheme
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

/** One primary action, a back or close affordance and scrollable content above the keyboard. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreatorScaffold(
    @StringRes title: Int,
    @DrawableRes navigationIcon: Int,
    @StringRes navigationLabel: Int,
    @StringRes action: Int,
    onNavigateUp: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionColor: Color? = null,
    enabled: Boolean = true,
    saving: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val appBar: @Composable () -> Unit = {
        TopAppBar(
            title = { Text(stringResource(title)) },
            navigationIcon = {
                IconButton(onClick = dropUnlessResumed(block = onNavigateUp), enabled = enabled) {
                    Icon(painterResource(navigationIcon), stringResource(navigationLabel))
                }
            },
        )
    }
    val primaryAction: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
                onClick = dropUnlessResumed(block = onAction),
                enabled = enabled,
                colors = if (actionColor != null) {
                    ButtonDefaults.buttonColors(
                        containerColor = actionColor,
                        contentColor = actionColor.contentColor,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                border = actionColor?.let {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                },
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

    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        // A landscape keyboard can leave less room than the two bars together.
        val scrollBars = maxHeight < MinHeightForFixedBars
        Scaffold(
            topBar = { if (!scrollBars) appBar() },
            bottomBar = { if (!scrollBars) primaryAction() },
            snackbarHost = snackbarHost,
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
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
                if (scrollBars) primaryAction()
            }
        }
    }
}
