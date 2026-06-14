// SelectedMemberAdapter.kt
package com.example.finaxman.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.R
import com.example.finaxman.model.SelectedMember

class SelectedMemberAdapter(
    private val members: MutableList<SelectedMember>,
    private val onRemove: (SelectedMember) -> Unit
) : RecyclerView.Adapter<SelectedMemberAdapter.VH>() {

   class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.tvName)
        val email: TextView = v.findViewById(R.id.tvEmail)
        val remove: ImageView = v.findViewById(R.id.btnRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_selected_member, parent, false)
        return VH(view)
    }

    override fun getItemCount() = members.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val member = members[position]

        holder.name.text = member.name
        holder.email.text = member.email

        holder.remove.setOnClickListener {
            it.isEnabled = false
            onRemove(member)
            it.postDelayed({ it.isEnabled = true }, 300)
        }
    }
}