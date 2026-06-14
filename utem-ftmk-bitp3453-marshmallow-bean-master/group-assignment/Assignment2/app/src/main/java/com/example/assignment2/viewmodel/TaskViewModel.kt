package com.example.assignment2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.assignment2.data.ITaskRepository
import com.example.assignment2.data.Task
import com.example.assignment2.ui.main.SortType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TaskViewModel(private val repo: ITaskRepository) : ViewModel() {

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks

    private var currentSort = SortType.NONE   // ⭐

    fun loadTasks() {
        viewModelScope.launch {
            val list = repo.getAll()
            _tasks.value = applySort(list)
        }
    }

    fun setSort(type: SortType) {
        currentSort = type
        _tasks.value = applySort(_tasks.value)   // ⭐ re-sort immediately
    }

    private fun applySort(list: List<Task>): List<Task> {
        return when (currentSort) {
            SortType.NONE -> list
            SortType.NAME -> list.sortedBy { it.title.lowercase() }
            SortType.DATE -> list.sortedBy { it.dueDate ?: Long.MAX_VALUE }
        }
    }

    fun addTask(title: String, dueDate: Long?) {
        val newList = _tasks.value + Task(
            id = System.currentTimeMillis(),
            title = title,
            dueDate = dueDate
        )

        _tasks.value = applySort(newList)

        viewModelScope.launch {
            repo.save(newList)
        }
    }

    fun toggleDone(task: Task) {
        val updated = _tasks.value.map {
            if (it.id == task.id) it.copy(done = !it.done) else it
        }

        _tasks.value = applySort(updated)

        viewModelScope.launch {
            repo.save(updated)
        }
    }
}
