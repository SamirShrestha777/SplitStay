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
 * Confirmation dialog for removing a settled household member (admin only).
 * Styled to match [DeleteHouseholdDialog].
 */
@Composable
fun RemoveMemberDialog(
    memberName: String,
    isRemoving: Boolean,
    removeError: String?,
    onConfirmRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val dangerRed = ErrorRed // #C0392B from HouseholdColors
    val displayName = memberName.ifBlank { "This member" }

    AlertDialog(
        onDismissRequest = { if (!isRemoving) onDismiss() },
        containerColor = CardBackground,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Remove member?",
                color = TitleColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "$displayName will lose access to this household. Their past expenses stay in the history.",
                    color = SubtitleGray,
                    fontSize = 14.sp
                )

                if (removeError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = removeError,
                        color = dangerRed,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRemove,
                enabled = !isRemoving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerRed,
                    contentColor = Color.White,
                    disabledContainerColor = dangerRed.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.6f)
                )
            ) {
                if (isRemoving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Remove",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isRemoving,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isRemoving) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray
                )
            ) {
                Text(
                    text = "Cancel",
                    color = if (isRemoving) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    )
}
