package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val name: String? = null,
    val password: String,
    val avatar_url: String? = null,
    val notification_enabled: Boolean = true
)
