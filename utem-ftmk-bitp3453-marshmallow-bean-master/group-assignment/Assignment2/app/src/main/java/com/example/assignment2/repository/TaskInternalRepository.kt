package com.example.assignment2.repository

import android.content.Context
import com.example.assignment2.data.ITaskRepository
import com.example.assignment2.data.Task
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class TaskInternalRepository(private val context: Context) : ITaskRepository {

    private val file = File(context.filesDir, "tasks.json")

    override suspend fun getAll(): List<Task> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()

        val json = file.readText()
        val type = object : TypeToken<List<Task>>() {}.type
        Gson().fromJson(json, type) ?: emptyList()
    }

    override suspend fun save(tasks: List<Task>) = withContext(Dispatchers.IO) {
        file.writeText(Gson().toJson(tasks))
    }
}
