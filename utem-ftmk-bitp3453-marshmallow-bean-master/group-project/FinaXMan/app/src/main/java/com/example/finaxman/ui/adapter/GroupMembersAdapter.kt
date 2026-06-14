// GroupMembersAdapter.kt
package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.R
import com.example.finaxman.data.entity.User

class GroupMembersAdapter(
    private val members: MutableList<User>,
    private val onRemove: (User) -> Unit
) : RecyclerView.Adapter<GroupMembersAdapter.MemberViewHolder>() {

    private var ownerId: Int = -1
    private var currentUserId: Int = -1

    fun updateData(newMembers: List<User>, ownerId: Int, currentUserId: Int) {
        this.ownerId = ownerId
        this.currentUserId = currentUserId
        members.clear()
        members.addAll(newMembers)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_group_member, parent, false)
        return MemberViewHolder(view)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        val member = members[position]
        holder.tvName.text = member.name ?: "Unknown"
        holder.tvEmail.text = member.email

        holder.tvOwnerBadge.visibility = if (member.user_id == ownerId) View.VISIBLE else View.GONE

        if (currentUserId == ownerId && member.user_id != ownerId) {
            holder.btnRemove.visibility = View.VISIBLE
            holder.btnRemove.setOnClickListener { onRemove(member) }
        } else {
            holder.btnRemove.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = members.size

     class MemberViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvEmail: TextView = view.findViewById(R.id.tvEmail)
        val tvOwnerBadge: TextView = view.findViewById(R.id.tvOwnerBadge)
        val btnRemove: ImageView = view.findViewById(R.id.btnRemove)
    }
}