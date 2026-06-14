package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val user_id: Int,
    val email: String,
    val name: String? = null,
    val password: String? = null,
    val avatar_url: String? = null,
    val notification_enabled: Boolean = true,
    val created_at: String? = null
)