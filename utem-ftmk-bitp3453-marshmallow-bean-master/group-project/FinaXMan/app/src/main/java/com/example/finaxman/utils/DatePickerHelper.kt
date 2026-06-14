package com.example.finaxman.utils

import android.app.DatePickerDialog
import android.content.Context
import android.widget.EditText
import java.util.*

object DatePickerHelper {
    fun attachDatePicker(context: Context, editText: EditText) {
        editText.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    editText.setText("$day/${month + 1}/$year")
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }
}
