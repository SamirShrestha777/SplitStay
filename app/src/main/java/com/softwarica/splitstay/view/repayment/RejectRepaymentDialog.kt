package com.softwarica.splitstay.view.repayment

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.softwarica.splitstay.viewmodel.repayment.MAX_REJECTION_REASON_LENGTH
import com.softwarica.splitstay.viewmodel.repayment.RejectDialogState

@Composable
fun RejectRepaymentDialog(
    state: RejectDialogState,
    onReasonChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject repayment") },
        text = {
            Column {
                Text("Tell ${state.item.name} why you are rejecting it. This cannot be undone.")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.reason,
                    onValueChange = onReasonChange,
                    label = { Text("Reason") },
                    enabled = !state.isSubmitting,
                    isError = state.reasonError != null,
                    supportingText = {
                        Text(
                            state.reasonError
                                ?: "${state.reason.length}/$MAX_REJECTION_REASON_LENGTH"
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                state.submitError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !state.isSubmitting) {
                Text(
                    when {
                        state.isSubmitting -> "Rejecting..."
                        state.submitError != null -> "Retry"
                        else -> "Reject"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text("Cancel")
            }
        }
    )
}
