package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Notification
import com.example.finaxman.data.remote.NotificationRemoteDataSource

class NotificationRepository(private val remote: NotificationRemoteDataSource) {

    suspend fun insertNotification(notification: Notification): SupabaseResult<Notification> {
        return try {
            val result = remote.insertNotification(notification)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to add notification")
        }
    }

    suspend fun getNotificationsForUser(userId: Int): SupabaseResult<List<Notification>> {
        return try {
            val result = remote.getNotificationsForUser(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch notifications")
        }
    }

    suspend fun markAllAsRead(userId: Int): SupabaseResult<Unit> {
        return try {
            remote.markAllAsRead(userId)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to mark as read")
        }
    }

    suspend fun countUnreadNotifications(userId: Int): SupabaseResult<Int> {
        return try {
            val result = remote.countUnreadNotifications(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to count notifications")
        }
    }

    suspend fun countAllNotifications(userId: Int): SupabaseResult<Int> { // <<< added
        return try {
            val result = remote.countAllNotifications(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to count notifications")
        }
    }

    suspend fun deleteNotification(notificationId: Int): SupabaseResult<Unit> {
        return try {
            remote.deleteNotification(notificationId)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to delete notification")
        }
    }

    suspend fun deleteAllNotifications(userId: Int): SupabaseResult<Unit> {
        return try {
            remote.deleteAllNotifications(userId)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to delete notifications")
        }
    }
}
