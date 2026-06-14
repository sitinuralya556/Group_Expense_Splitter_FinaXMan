package com.example.assignment2.data

interface ITaskRepository {
    suspend fun getAll(): List<Task>
    suspend fun save(tasks: List<Task>)
}