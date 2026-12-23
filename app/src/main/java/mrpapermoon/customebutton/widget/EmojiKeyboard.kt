package mrpapermoon.customebutton.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mrpapermoon.customebutton.R

// Coffee defaults to emoji presentation, so its icon explicitly requests the text form.
internal val profileSymbols = listOf(
    "★", "♥", "☀", "♞", "✿", "♫", "✦", "☘", "☂", "◆", "☾", "✈", "∞", "☕\uFE0E", "❄", "✧",
    "♛", "♠", "♣", "♦", "✌", "☁", "●", "▲", "✪", "☯", "☮", "♬", "✓", "✚", "→", "←",
)

/** Insert Unicode from gemoji or plain-text icons at the current cursor. */
@Composable
internal fun EmojiKeyboard(input: UnicodeInput, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val categories by produceState<List<List<String>>>(emptyList(), assets) {
        value = withContext(Dispatchers.IO) {
            assets.open("gemoji.txt").bufferedReader().useLines { lines ->
                lines.filter(String::isNotBlank).map { it.split(' ') }.toMutableList().apply { add(1, profileSymbols) }
            }
        }
    }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.weight(1f)) {
                    itemsIndexed(categories) { index, group ->
                        val active = index == selected
                        val icons = stringResource(R.string.profile_icons)
                        Surface(
                            modifier = Modifier.size(48.dp).clip(CircleShape).semantics {
                                if (group === profileSymbols) contentDescription = icons
                            }.selectable(
                                selected = active, role = Role.Tab, onClick = { selected = index }
                            ),
                            color = if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(group.first(), fontSize = 21.sp)
                            }
                        }
                    }
                }
                IconButton(onClick = input::backspace, enabled = input.text.isNotEmpty()) {
                    Icon(painterResource(R.drawable.profile_delete_24), stringResource(R.string.profile_delete))
                }
            }
            key(selected) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(48.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    items(categories.getOrNull(selected).orEmpty()) { symbol ->
                        Box(
                            Modifier.size(48.dp).clip(CircleShape)
                                .clickable(role = Role.Button) { input.insert(symbol) },
                            contentAlignment = Alignment.Center,
                        ) { Text(symbol, fontSize = 25.sp) }
                    }
                }
            }
        }
    }
}
