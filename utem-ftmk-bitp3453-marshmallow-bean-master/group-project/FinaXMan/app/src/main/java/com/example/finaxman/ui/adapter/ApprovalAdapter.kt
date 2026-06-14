// ApprovalAdapter.kt
package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.data.entity.Settlement
import com.example.finaxman.databinding.ItemApprovalBinding
import com.example.finaxman.model.SettlementWithNames

class ApprovalAdapter(
    private var approvals: List<SettlementWithNames>,
    private val onApprove: (Settlement) -> Unit,
    private val onReject: (Settlement) -> Unit
) : RecyclerView.Adapter<ApprovalAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemApprovalBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SettlementWithNames) {
            val settlement = item.settlement

            binding.tvTitle.text = "${item.senderName} claims payment of RM ${String.format("%.2f", settlement.amount)}"
            binding.tvGroup.text = "Group: ${item.groupName}"

            binding.btnApprove.setOnClickListener { onApprove(settlement) }
            binding.btnReject.setOnClickListener { onReject(settlement) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemApprovalBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(approvals[position])
    }

    override fun getItemCount(): Int = approvals.size

    fun updateData(newList: List<SettlementWithNames>) {
        approvals = newList
        notifyDataSetChanged()
    }
}