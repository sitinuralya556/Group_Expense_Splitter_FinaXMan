package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class SettlementItem(
    val allocation_id: Int? = null,
    val settlement_id: Int,
    val split_id: Int,
    val amount_paid: Double
)