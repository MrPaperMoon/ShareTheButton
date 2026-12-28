package mrpapermoon.customebutton.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

@Composable
internal fun TileList(
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 8.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        userScrollEnabled = lifecycle.value == Lifecycle.State.RESUMED,
        content = content,
    )
}
