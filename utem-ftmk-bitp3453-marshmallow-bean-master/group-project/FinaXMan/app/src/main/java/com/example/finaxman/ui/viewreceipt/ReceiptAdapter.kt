package com.example.finaxman.ui.viewreceipt

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ReceiptAdapter(
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<ReceiptAdapter.ReceiptViewHolder>() {

    private var receipts: List<String> = emptyList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false) as TextView
        return ReceiptViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReceiptViewHolder, position: Int) {
        val receipt = receipts[position]
        holder.textView.text = receipt
        holder.textView.setOnClickListener {
            onItemClick(receipt)
        }
    }

    override fun getItemCount(): Int = receipts.size

    class ReceiptViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)
}