package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.AppNotification

interface NotificationRepository {
    suspend fun getNotifications(): Result<List<AppNotification>>

    suspend fun markRead(notificationId: String): Result<Unit>

    suspend fun markAllRead(): Result<Unit>
}