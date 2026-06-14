// ExpenseAdapter.kt
package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.data.entity.Expense
import com.example.finaxman.databinding.ItemExpenseBinding
import java.text.SimpleDateFormat
import java.util.*

class ExpenseAdapter(
    private var expenses: List<Expense>,
    private val currentUserId: Int,
    private var userMap: Map<Int, String> = emptyMap(),
    private val onItemClick: (Expense) -> Unit,
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    inner class ExpenseViewHolder(private val binding: ItemExpenseBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(expense: Expense) {
            binding.root.setOnClickListener { onItemClick(expense) }
            binding.tvExpenseTitle.text = expense.description ?: "Expense"

            val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
            val dateStr = try {
                val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                // Handle optional time part if present
                val date = if (expense.date.contains("T")) {
                     SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).parse(expense.date)
                } else {
                     isoFormat.parse(expense.date)
                }
                sdf.format(date ?: Date())
            } catch (_: Exception) {
                // Fallback to original string or empty
                expense.date
            }

            val payerName = if (expense.payer_user_id == currentUserId) {
                "You"
            } else {
                userMap[expense.payer_user_id] ?: "Member ${expense.payer_user_id}"
            }

            binding.tvExpenseSubtitle.text = "Paid by $payerName • $dateStr"
            binding.tvExpenseAmount.text = String.format("RM %.2f", expense.total_amount)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val binding = ItemExpenseBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ExpenseViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        holder.bind(expenses[position])
    }

    override fun getItemCount(): Int = expenses.size

    fun updateData(newExpenses: List<Expense>) {
        expenses = newExpenses
        notifyDataSetChanged()
    }

    fun updateUserMap(newUserMap: Map<Int, String>) {
        userMap = newUserMap
        notifyDataSetChanged()
    }
}