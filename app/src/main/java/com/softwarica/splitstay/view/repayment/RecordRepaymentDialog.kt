package com.softwarica.splitstay.view.repayment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.softwarica.splitstay.viewmodel.repayment.RecordRepaymentState

@Composable
internal fun RecordRepaymentDialog(
    state: RecordRepaymentState,
    isSubmitting: Boolean,
    onRecipientChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onRetryLoad: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val canSave = !state.isLoadingMembers && state.loadError == null && state.recipients.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record repayment") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    state.isLoadingMembers -> CircularProgressIndicator()

                    state.loadError != null -> {
                        Text(state.loadError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRetryLoad) { Text("Retry") }
                    }

                    state.recipients.isEmpty() ->
                        Text("There is no other member to pay yet.")

                    else -> {
                        Text("Who are you paying?")
                        state.recipients.forEach { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = state.toUserId == member.userId,
                                        enabled = !isSubmitting,
                                        role = Role.RadioButton,
                                        onClick = { onRecipientChange(member.userId) }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = state.toUserId == member.userId,
                                    onClick = null,
                                    enabled = !isSubmitting
                                )
                                Text(member.name)
                            }
                        }
                        state.recipientError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                        OutlinedTextField(
                            value = state.amountText,
                            onValueChange = onAmountChange,
                            label = { Text("Amount (NPR)") },
                            enabled = !isSubmitting,
                            singleLine = true,
                            isError = state.amountError != null,
                            supportingText = state.amountError?.let { error -> { Text(error) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            label = { Text("Title (optional)") },
                            enabled = !isSubmitting,
                            singleLine = true,
                            isError = state.titleError != null,
                            supportingText = state.titleError?.let { error -> { Text(error) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                        state.submitError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canSave && !isSubmitting) {
                Text(
                    when {
                        isSubmitting -> "Saving..."
                        state.submitError != null -> "Retry"
                        else -> "Record"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}
