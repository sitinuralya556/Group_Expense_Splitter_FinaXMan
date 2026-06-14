package com.example.assignment2.ui.main

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignment2.R
import com.example.assignment2.repository.TaskInternalRepository
import com.example.assignment2.viewmodel.TaskViewModel
import com.example.assignment2.viewmodel.TaskViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.example.assignment2.ui.settings.SettingsActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.assignment2.data.ThemePreference
import android.widget.Button
import android.app.DatePickerDialog
import java.util.Calendar
import android.widget.LinearLayout

class MainActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels {
        TaskViewModelFactory(TaskInternalRepository(this))
    }

    private var currentSort = SortType.NONE   // ⭐ NEW

    override fun onCreate(savedInstanceState: Bundle?) {

        val themePref = ThemePreference(this)

        lifecycleScope.launch {
            themePref.darkModeFlow.collectLatest {
                AppCompatDelegate.setDefaultNightMode(
                    if (it) AppCompatDelegate.MODE_NIGHT_YES
                    else AppCompatDelegate.MODE_NIGHT_NO
                )
            }
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recycler = findViewById<RecyclerView>(R.id.rvTasks)
        val fab = findViewById<FloatingActionButton>(R.id.fabAdd)
        val btnSettings = findViewById<Button>(R.id.btnSettings)
        val btnSort = findViewById<Button>(R.id.btnSort)

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // ⭐ Sort Button Menu
        btnSort.setOnClickListener {
            showSortDialog()
        }

        val adapter = TaskAdapter(emptyList()) { task ->
            viewModel.toggleDone(task)
        }

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        lifecycleScope.launch {
            viewModel.tasks.collectLatest { list ->
                val sorted = applySorting(list)
                adapter.submitList(sorted)
            }
        }

        fab.setOnClickListener {
            showAddDialog()
        }

        viewModel.loadTasks()
    }

    // ================= SORT LOGIC =================

    private fun applySorting(list: List<com.example.assignment2.data.Task>): List<com.example.assignment2.data.Task> {
        return when (currentSort) {
            SortType.NONE -> list
            SortType.NAME -> list.sortedBy { it.title.lowercase() }
            SortType.DATE -> list.sortedBy { it.dueDate ?: Long.MAX_VALUE }
        }
    }

    private fun showSortDialog() {
        val options = arrayOf("None", "By Name (A → Z)", "By Date (Near → Far)")

        AlertDialog.Builder(this)
            .setTitle("Sort Tasks")
            .setItems(options) { _, which ->
                val sortType = when (which) {
                    1 -> SortType.NAME
                    2 -> SortType.DATE
                    else -> SortType.NONE
                }
                viewModel.setSort(sortType)   // ⭐ THIS is the key
            }
            .show()
    }

    // ================= ADD TASK DIALOG =================

    @SuppressLint("SetTextI18n")
    private fun showAddDialog() {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 20, 40, 0)

        val input = EditText(this)
        input.hint = "Task title"

        val btnDate = Button(this)
        btnDate.text = "Pick Due Date (Optional)"

        var pickedDate: Long? = null

        btnDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this,
                { _, y, m, d ->
                    val picked = Calendar.getInstance()
                    picked.set(y, m, d)
                    pickedDate = picked.timeInMillis
                    btnDate.text = "Due: ${d}/${m + 1}/${y}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        layout.addView(input)
        layout.addView(btnDate)

        AlertDialog.Builder(this)
            .setTitle("New Task")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val title = input.text.toString()
                if (title.isNotBlank()) {
                    viewModel.addTask(title, pickedDate)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
