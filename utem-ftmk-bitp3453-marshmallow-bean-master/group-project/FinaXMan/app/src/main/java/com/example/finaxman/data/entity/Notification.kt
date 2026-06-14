package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class Notification(
    val notification_id: Int? = null,
    val user_id: Int,
    val group_id: Int,
    val message: String,
    val is_read: Boolean = false,
    val created_at: Long = System.currentTimeMillis()
)