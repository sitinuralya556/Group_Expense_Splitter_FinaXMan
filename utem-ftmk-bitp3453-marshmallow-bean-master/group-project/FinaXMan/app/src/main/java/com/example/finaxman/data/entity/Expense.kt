package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class Expense(
    val expense_id: Int? = null,
    val group_id: Int,
    val category: String,
    val date: String, // timestamp
    val total_amount: Double,
    val description: String? = null,
    val split_method: String, // "equal" or "custom"
    val payer_user_id: Int
)