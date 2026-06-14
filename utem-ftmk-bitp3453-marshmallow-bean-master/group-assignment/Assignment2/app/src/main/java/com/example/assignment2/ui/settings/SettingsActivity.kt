package com.example.assignment2.ui.settings

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.assignment2.R
import com.example.assignment2.data.ExportUtil
import com.example.assignment2.data.ThemePreference
import com.example.assignment2.repository.TaskInternalRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    @SuppressLint("UseSwitchCompatOrMaterialCode")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val switchDark = findViewById<Switch>(R.id.switchDark)
        val btnBackup = findViewById<Button>(R.id.btnBackup)

        val themePref = ThemePreference(this)
        val repo = TaskInternalRepository(this)

        lifecycleScope.launch {
            themePref.darkModeFlow.collectLatest {
                switchDark.isChecked = it
                AppCompatDelegate.setDefaultNightMode(
                    if (it) AppCompatDelegate.MODE_NIGHT_YES
                    else AppCompatDelegate.MODE_NIGHT_NO
                )
            }
        }

        switchDark.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                themePref.setDarkMode(isChecked)
            }
        }

        btnBackup.setOnClickListener {
            lifecycleScope.launch {
                val tasks = repo.getAll()
                ExportUtil.exportTasks(this@SettingsActivity, tasks)
                Toast.makeText(this@SettingsActivity, "Backup saved to Downloads", Toast.LENGTH_SHORT).show()
            }
        }
    }
}