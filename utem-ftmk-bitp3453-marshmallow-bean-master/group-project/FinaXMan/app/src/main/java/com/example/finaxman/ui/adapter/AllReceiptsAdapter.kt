package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.databinding.ItemReceiptCardBinding
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.finaxman.model.ReceiptWithExpense

class AllReceiptsAdapter(
    private var receipts: List<ReceiptWithExpense>,
    private val onItemClick: (ReceiptWithExpense) -> Unit
) : RecyclerView.Adapter<AllReceiptsAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    class ViewHolder(val binding: ItemReceiptCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReceiptCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = receipts[position]
        val expense = item.expense

        holder.binding.tvReceiptTitle.text = expense.description ?: expense.category

        // Parse date string from Supabase
        val dateStr = try {
            val parsedDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).parse(expense.date)
            dateFormat.format(parsedDate!!)
        } catch (_: Exception) {
            expense.date.take(10) // fallback: first 10 chars yyyy-MM-dd
        }

        holder.binding.tvReceiptSubtitle.text = "${item.groupName} • $dateStr"
        holder.binding.tvReceiptAmount.text = String.format("RM %.2f", expense.total_amount)

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = receipts.size

    fun updateData(newReceipts: List<ReceiptWithExpense>) {
        receipts = newReceipts
        notifyDataSetChanged()
    }
}
