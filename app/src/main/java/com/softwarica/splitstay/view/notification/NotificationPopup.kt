package com.softwarica.splitstay.view.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.viewmodel.notification.NotificationsViewModel

private val Cream = Color(0xFFFFFCF2)
private val DarkGreen = Color(0xFF183D32)
private val Grey = Color(0xFF85877D)
private val Mustard = Color(0xFFD9A441)
private val Border = Color(0xFFE8E4D8)
private val UnreadYellow = Color(0xFFFFF5D9)

@Composable
fun NotificationPopupHost(
    householdId: String,
    onDismiss: () -> Unit
) {
    val vm: NotificationsViewModel = viewModel(
        key = "notifications_$householdId",
        factory = NotificationsViewModel.Factory()
    )
    val notifications by vm.notifications.collectAsState()

    // Refresh every time the popup opens so the history is current.
    LaunchedEffect(Unit) { vm.load() }

    NotificationPopup(
        notifications = notifications,
        onMarkRead = vm::markRead,
        onMarkAllRead = vm::markAllRead,
        onDismiss = onDismiss
    )
}

@Composable
fun NotificationPopup(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val unreadCount = notifications.count { !it.isRead }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.TopEnd
    ) {

        Column(
            modifier = Modifier
                .padding(top = 64.dp, end = 12.dp)
                .widthIn(max = 350.dp)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Cream)
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Notifications",
                        color = DarkGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "$unreadCount unread notifications",
                        color = Grey,
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = "Mark all read",
                    color = if (unreadCount > 0) DarkGreen else Grey,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = unreadCount > 0) {
                            onMarkAllRead()
                        }
                        .padding(6.dp)
                )
            }

            HorizontalDivider(color = Border)

            if (notifications.isEmpty()) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = Grey,
                        modifier = Modifier.size(32.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "You're all caught up!",
                        color = DarkGreen,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "New notifications will appear here.",
                        color = Grey,
                        fontSize = 11.sp
                    )
                }

            } else {

                LazyColumn(
                    modifier = Modifier.heightIn(max = 370.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {

                    items(
                        items = notifications,
                        key = { it.id }
                    ) { notification ->

                        NotificationItem(
                            notification = notification,
                            onClick = {
                                if (!notification.isRead) {
                                    onMarkRead(notification.id)
                                }
                            }
                        )

                        HorizontalDivider(color = Border)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: AppNotification,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (!notification.isRead) UnreadYellow
                else Color.White
            )
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.Top
    ) {

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFFF0EDE3)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = notification.title,
                color = DarkGreen,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = notification.message,
                color = Grey,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (notification.isRead) "Read" else "Unread",
                color = if (notification.isRead) Grey else Mustard,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (!notification.isRead) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Mustard)
            )
        }
    }
}