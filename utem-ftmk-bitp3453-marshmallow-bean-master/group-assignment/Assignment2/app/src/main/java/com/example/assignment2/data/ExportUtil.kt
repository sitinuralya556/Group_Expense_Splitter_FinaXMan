package com.example.assignment2.data

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.google.gson.Gson

object ExportUtil {

    fun exportTasks(context: Context, tasks: List<Task>) {

        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "tasks_${System.currentTimeMillis()}.json")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return

        resolver.openOutputStream(uri)?.use { stream ->
            val json = Gson().toJson(tasks)
            stream.write(json.toByteArray())
        }
    }
}