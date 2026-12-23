package mrpapermoon.customebutton.ui.profile

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.NotificationEntry
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.widget.messageResource

internal fun LazyListScope.notificationHistory(state: HistoryState, handler: EventHandler) {
    item(key = "history-heading") {
        Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                stringResource(R.string.notification_history),
                Modifier.padding(top = 20.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
    val page = state.page
    val failure = state.failure
    if (failure?.operation == HistoryEvent.Refresh) {
        item(key = "history-refresh-error") { HistoryRetry(failure, handler) }
    }
    items(page?.items.orEmpty(), key = { it.id }, contentType = { "notification" }) { entry ->
        NotificationRow(entry)
    }
    item(key = "history-footer") {
        when {
            failure?.operation == HistoryEvent.More -> HistoryRetry(failure, handler)
            failure != null -> Unit
            page == null || state.loading == HistoryEvent.More ->
                CircularProgressIndicator(Modifier.padding(20.dp).size(28.dp))
            page.items.isEmpty() -> Text(
                stringResource(R.string.notification_history_empty),
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            page.nextBefore != null -> TextButton(
                onClick = { handler.onEvent(HistoryEvent.More) },
                enabled = state.loading == null,
            ) {
                Text(stringResource(R.string.notification_history_more))
            }
        }
    }
}

@Composable
private fun HistoryRetry(failure: HistoryFailure, handler: EventHandler) {
    Column(
        Modifier.padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(failure.error.messageResource()),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { handler.onEvent(failure.operation) }) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun NotificationRow(entry: NotificationEntry) {
    val colors = MaterialTheme.colorScheme
    val direction = if (entry.incoming) R.string.notification_incoming else R.string.notification_outgoing
    val time = DateUtils.formatDateTime(
        LocalContext.current,
        entry.sentAtMillis,
        DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
    )
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = if (entry.incoming) colors.tertiaryContainer else colors.primaryContainer,
        ) {
            Icon(
                painterResource(R.drawable.notification_arrow_24),
                contentDescription = null,
                modifier = Modifier.padding(9.dp).rotate(if (entry.incoming) 180f else 0f),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(direction, entry.peerName),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(time, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            Text(entry.title, style = MaterialTheme.typography.titleMedium)
            if (entry.message.isNotBlank()) {
                Text(entry.message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
