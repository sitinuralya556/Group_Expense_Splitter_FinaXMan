package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class Group(
    val group_id: Int? = null,
    val name: String,
    val description: String? = null,
    val creator_user_id: Int,
    val is_active: Boolean = true,
    val created_at: String? = null
)