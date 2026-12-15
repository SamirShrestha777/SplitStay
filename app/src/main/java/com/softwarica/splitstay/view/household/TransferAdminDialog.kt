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
 * Confirmation dialog for transferring household administration to another member (owner only).
 * Styled to match [RemoveMemberDialog].
 */
@Composable
fun TransferAdminDialog(
    memberName: String,
    isTransferring: Boolean,
    transferError: String?,
    onConfirmTransfer: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayName = memberName.ifBlank { "This member" }

    AlertDialog(
        onDismissRequest = { if (!isTransferring) onDismiss() },
        containerColor = CardBackground,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Make $displayName the admin?",
                color = TitleColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "You will become a regular member.",
                    color = SubtitleGray,
                    fontSize = 14.sp
                )

                if (transferError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = transferError,
                        color = ErrorRed,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmTransfer,
                enabled = !isTransferring,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    contentColor = Color.White,
                    disabledContainerColor = PrimaryGreen.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.6f)
                )
            ) {
                if (isTransferring) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Make admin",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isTransferring,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isTransferring) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray
                )
            ) {
                Text(
                    text = "Cancel",
                    color = if (isTransferring) SubtitleGray.copy(alpha = 0.4f) else SubtitleGray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    )
}
