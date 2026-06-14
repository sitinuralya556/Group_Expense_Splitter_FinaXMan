package com.example.finaxman.data.entity

import kotlinx.serialization.Serializable

@Serializable
data class ReceiptInsertDto(
    val expense_id: Int,
    val image_path: String,
    val image_url: String?
)