package com.example.finaxman.model

import com.example.finaxman.data.entity.User

data class SplitMember(
    val user: User,
    var amount: Double = 0.0
)