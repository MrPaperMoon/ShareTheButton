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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.R

// Leave room for the default FAB and its two 16 dp margins at the end of a scroll.
internal val ListContentPadding = PaddingValues(top = 16.dp, bottom = 88.dp)

@Composable
internal fun ListScaffold(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    @StringRes actionLabel: Int,
    onAdd: () -> Unit,
    snackbarHost: @Composable () -> Unit = { ScreenSnackbarHost(message = null) },
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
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
            FloatingActionButton(onClick = dropUnlessResumed(block = onAdd)) {
                Icon(painterResource(R.drawable.baseline_add_24), stringResource(actionLabel))
            }
        },
        content = content,
    )
}
