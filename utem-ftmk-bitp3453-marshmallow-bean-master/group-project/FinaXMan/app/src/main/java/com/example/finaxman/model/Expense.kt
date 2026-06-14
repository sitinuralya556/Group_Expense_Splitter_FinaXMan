package com.example.finaxman.model

data class Expense(
    val description: String,
    val amount: Double,
    val date: String,
    val paidBy: String,
    val splitMethod: SplitMethod,
    val allocations: Map<String, Double> = emptyMap(),
    val receiptUri: String? = null
)
