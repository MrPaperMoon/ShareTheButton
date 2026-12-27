package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R

// A 56 dp FAB and a 16 dp gap on either side.
private val FabClearance = 88.dp

/** Use the same compact height for the list and the card preview. */
internal val isCompactListHeight: Boolean
    @Composable get() = LocalWindowInfo.current.containerDpSize.height < 480.dp

/** In a short window, leave space beside the FAB so the last row stays in view at the end of a scroll. */
internal val ListContentPadding: PaddingValues
    @Composable get() = if (isCompactListHeight) {
        PaddingValues(top = 8.dp, end = FabClearance, bottom = 8.dp)
    } else {
        PaddingValues(top = 16.dp, bottom = FabClearance)
    }

/** Applies the tab's [modifier] around the list header, content and add action. */
@Composable
internal fun ListScaffold(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    @StringRes actionLabel: Int,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = { ScreenSnackbarHost(message = null) },
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = snackbarHost,
        topBar = {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = stringResource(subtitle),
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(R.drawable.baseline_add_24), stringResource(actionLabel))
            }
        },
        content = content,
    )
}
