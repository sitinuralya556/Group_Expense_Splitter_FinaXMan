package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class Settlement(
    val settlement_id: Int? = null,
    val group_id: Int,
    val expense_id: Int? = null,
    val sender_user_id: Int,
    val receiver_user_id: Int,
    val amount: Double,
    val status: String,   // PENDING, APPROVED, REJECTED
    val created_at: Long = System.currentTimeMillis()
)