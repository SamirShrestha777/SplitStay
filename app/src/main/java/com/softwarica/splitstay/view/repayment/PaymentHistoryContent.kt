package com.softwarica.splitstay.view.repayment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.viewmodel.repayment.RepaymentHistoryItem
import com.softwarica.splitstay.viewmodel.repayment.RepaymentTab
import com.softwarica.splitstay.viewmodel.repayment.RepaymentUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RepaymentTabSwitch(
    selected: RepaymentTab,
    onSelected: (RepaymentTab) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        RepaymentTab.entries.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = selected == tab,
                onClick = { onSelected(tab) },
                shape = SegmentedButtonDefaults.itemShape(index, RepaymentTab.entries.size)
            ) {
                Text(if (tab == RepaymentTab.OPEN) "Open" else "History")
            }
        }
    }
}

@Composable
internal fun PaymentHistoryContent(
    state: RepaymentUiState,
    onRefreshClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isHistoryLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp))
                } else {
                    TextButton(onClick = onRefreshClick) {
                        Text(if (state.historyErrorMessage != null) "Retry" else "Refresh")
                    }
                }
            }
        }

        state.historyErrorMessage?.let { message ->
            item { HistoryMessage(message) }
        }

        if (state.history.isEmpty() && !state.isHistoryLoading && state.historyErrorMessage == null) {
            item { HistoryMessage("No payment history yet.") }
        }

        items(items = state.history, key = { it.id }) { item ->
            HistoryRow(item)
        }
    }
}

@Composable
private fun HistoryMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    )
}

@Composable
private fun HistoryRow(item: RepaymentHistoryItem) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (item.sentByMe) "Sent" else "Received",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatNpr(item.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "From: ${item.senderName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "To: ${item.recipientName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (item.title.isNotBlank()) {
                Text(item.title, style = MaterialTheme.typography.bodySmall, color = secondary)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = item.dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = statusLabel(item.status),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (item.status == RepaymentStatus.REJECTED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            if (item.status == RepaymentStatus.REJECTED && !item.rejectionReason.isNullOrBlank()) {
                Text(
                    text = "Reason: ${item.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary
                )
            }
        }
    }
}

private fun statusLabel(status: RepaymentStatus): String = when (status) {
    RepaymentStatus.PENDING -> "Pending"
    RepaymentStatus.AWAITING_APPROVAL -> "Awaiting approval"
    RepaymentStatus.PAID -> "Paid"
    RepaymentStatus.REJECTED -> "Rejected"
}
