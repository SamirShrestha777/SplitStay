package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.AppNotification
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order

class NotificationRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client
) : NotificationRepository {

    private fun requireUserId(): String =
        client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("No authenticated user found.")

    override suspend fun getNotifications(): Result<List<AppNotification>> =
        runCatching {
            val userId = requireUserId()

            client.postgrest.from("notifications")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<AppNotification>()
        }

    override suspend fun markRead(notificationId: String): Result<Unit> =
        runCatching {
            val userId = requireUserId()

            client.postgrest.from("notifications").update({
                set("is_read", true)
            }) {
                filter {
                    eq("id", notificationId)
                    eq("user_id", userId)
                }
            }

            Unit
        }

    override suspend fun markAllRead(): Result<Unit> =
        runCatching {
            val userId = requireUserId()

            client.postgrest.from("notifications").update({
                set("is_read", true)
            }) {
                filter {
                    eq("user_id", userId)
                    eq("is_read", false)
                }
            }

            Unit
        }
}