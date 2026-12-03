package com.softwarica.splitstay.view.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Confirmation dialog for leaving a settled household (non-owner members only).
 * Styled to match [RemoveMemberDialog] and [TransferAdminDialog].
 */
@Composable
fun LeaveHouseholdDialog(
    householdName: String,
    isLeaving: Boolean,
    leaveError: String?,
    onConfirmLeave: () -> Unit,
    onDismiss: () -> Unit
) {
    val dangerRed = ErrorRed // #C0392B from HouseholdColors
    val displayName = householdName.ifBlank { "this household" }

    AlertDialog(
        onDismissRequest = { if (!isLeaving) onDismiss() },
        containerColor = CardBackground,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Leave $displayName?",
                color = TitleColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "You will lose access.",
                    color = SubtitleGray,
                    fontSize = 14.sp
                )

                if (leaveError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = leaveError,
                        color = dangerRed,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmLeave,
                enabled = !isLeaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerRed,
                    contentColor = Color.White,
                    disabledContainerColor = dangerRed.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.6f)
                )
            ) {
                if (isLeaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Leave",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isLeaving,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isLeaving) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray
                )
            ) {
                Text(
                    text = "Cancel",
                    color = if (isLeaving) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    )
}
