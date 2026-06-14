// GroupAdapter.kt
package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.data.entity.Group
import com.example.finaxman.databinding.ItemGroupBinding

class GroupAdapter(
    private var groups: List<Group>,
    private var groupTotals: Map<Int, Double>,
    private val onGroupClick: (Group) -> Unit
) : RecyclerView.Adapter<GroupAdapter.GroupViewHolder>() {

    inner class GroupViewHolder(private val binding: ItemGroupBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(group: Group) {
            binding.tvGroupName.text = group.name

            val total = groupTotals[group.group_id] ?: 0.0
            binding.tvGroupTotal.text = String.format("RM %.2f", total)

            binding.tvMemberCount.text = "Tap to view details"

            binding.root.setOnClickListener {
                onGroupClick(group)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemGroupBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        holder.bind(groups[position])
    }

    override fun getItemCount(): Int = groups.size

    fun updateData(
        newGroups: List<Group>,
        newTotals: Map<Int, Double>
    ) {
        groups = newGroups
        groupTotals = newTotals
        notifyDataSetChanged()
    }
}