package com.example.assignment2.data

data class Task(
    val id: Long = 0,
    val title: String,
    val done: Boolean = false,
    val dueDate: Long? = null
)