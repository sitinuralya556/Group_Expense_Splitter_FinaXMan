package com.example.finaxman.model

import com.example.finaxman.data.entity.Expense
import com.example.finaxman.data.entity.Receipt

data class ReceiptWithExpense(
    val receipt: Receipt?,   // ✅ nullable
    val expense: Expense,
    val groupName: String
)