package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class GroupMember(
    val group_id: Int,
    val user_id: Int,
    val joined_at: String? = null
)