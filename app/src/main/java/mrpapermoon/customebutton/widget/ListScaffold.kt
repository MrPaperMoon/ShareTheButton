package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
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

/** In short windows the header scrolls out of the way, even with large system fonts. */
@OptIn(ExperimentalMaterial3Api::class)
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
    val scrollBehavior = if (isCompactListHeight) TopAppBarDefaults.enterAlwaysScrollBehavior() else null
    Scaffold(
        modifier = if (scrollBehavior == null) {
            modifier
        } else {
            modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        },
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = { ListHeading(title, subtitle) },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(R.drawable.baseline_add_24), stringResource(actionLabel))
            }
        },
        content = content,
    )
}

@Composable
private fun ListHeading(@StringRes title: Int, @StringRes subtitle: Int) {
    Column(Modifier.padding(top = 10.dp, end = 16.dp, bottom = 10.dp)) {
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
}
