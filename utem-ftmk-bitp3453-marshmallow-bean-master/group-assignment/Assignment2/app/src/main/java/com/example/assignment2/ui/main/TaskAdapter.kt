package com.example.assignment2.ui.main

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment2.R
import com.example.assignment2.data.Task
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TaskAdapter(
    private var tasks: List<Task>,
    private val onChecked: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val chkDone: CheckBox = itemView.findViewById(R.id.chkDone)
        val txtTitle: TextView = itemView.findViewById(R.id.txtTitle)
        val txtSub: TextView = itemView.findViewById(R.id.txtSub)
        val row: LinearLayout = itemView.findViewById(R.id.taskRow)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    @SuppressLint("UseKtx")
    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]

        holder.txtTitle.text = task.title
        holder.chkDone.setOnCheckedChangeListener(null)
        holder.chkDone.isChecked = task.done

        val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        holder.txtSub.text =
            if (task.done) "Completed"
            else task.dueDate?.let { "Due: ${format.format(Date(it))}" } ?: ""

        if (task.done) {
            holder.txtTitle.setTextColor(Color.GRAY)
            holder.txtSub.setTextColor(Color.GRAY)
            holder.row.alpha = 0.5f
        } else {
            holder.txtTitle.setTextColor(Color.BLACK)
            holder.txtSub.setTextColor(Color.parseColor("#777777"))
            holder.row.alpha = 1f
        }

        holder.chkDone.setOnCheckedChangeListener { _, _ ->
            onChecked(task)
        }
    }

    override fun getItemCount(): Int = tasks.size

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(newList: List<Task>) {
        tasks = newList
        notifyDataSetChanged()
    }
}
