package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class ExpenseSplit(
    val split_id: Int? = null,
    val expense_id: Int,
    val user_id: Int,
    val share_amount: Double
)