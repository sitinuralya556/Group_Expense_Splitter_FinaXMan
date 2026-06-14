package com.example.finaxman.model

data class PairBalance(
    val debtorId: Int,
    val payerId: Int,
    var remaining: Double
)