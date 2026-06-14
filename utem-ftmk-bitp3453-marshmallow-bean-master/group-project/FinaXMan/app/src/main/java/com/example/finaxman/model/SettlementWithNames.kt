package com.example.finaxman.model

import com.example.finaxman.data.entity.Settlement

data class SettlementWithNames(
    val settlement: Settlement,
    val senderName: String,
    val groupName: String
)