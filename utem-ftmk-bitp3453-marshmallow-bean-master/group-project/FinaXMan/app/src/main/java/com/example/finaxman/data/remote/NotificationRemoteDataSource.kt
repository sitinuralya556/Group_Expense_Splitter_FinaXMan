package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.Notification
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.jan.supabase.postgrest.query.Order

class NotificationRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertNotification(notification: Notification): Notification = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.NOTIFICATIONS)
            .insert(notification) {
                select()
            }
            .decodeSingle()
    }

    suspend fun getNotificationsForUser(userId: Int): List<Notification> =
        withContext(Dispatchers.IO) {
            client
                .from(SupabaseTables.NOTIFICATIONS)
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList()
        }

    suspend fun markAllAsRead(userId: Int) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.NOTIFICATIONS)
            .update({
                set("is_read", true)
            }) {
                filter { eq("user_id", userId) }
            }
    }

    suspend fun countUnreadNotifications(userId: Int): Int =
        withContext(Dispatchers.IO) {
            client
                .from(SupabaseTables.NOTIFICATIONS)
                .select {
                    filter {
                        eq("user_id", userId)
                        eq("is_read", false)
                    }
                }
                .decodeList<Notification>()
                .size
        }

    suspend fun deleteNotification(notificationId: Int) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.NOTIFICATIONS)
            .delete {
                filter { eq("notification_id", notificationId) }
            }
    }

    suspend fun deleteAllNotifications(userId: Int) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.NOTIFICATIONS)
            .delete {
                filter { eq("user_id", userId) }
            }
    }

    suspend fun countAllNotifications(userId: Int): Int =
        withContext(Dispatchers.IO) {
            client
                .from(SupabaseTables.NOTIFICATIONS)
                .select {
                    filter { eq("user_id", userId) }
                }
                .decodeList<Notification>()
                .size
        }
}