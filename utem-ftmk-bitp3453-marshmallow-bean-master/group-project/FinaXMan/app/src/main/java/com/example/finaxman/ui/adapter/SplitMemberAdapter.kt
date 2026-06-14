package com.example.finaxman.ui.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.R
import com.example.finaxman.model.SplitMember

class SplitMemberAdapter(
    private val members: List<SplitMember>,
    private val onAmountChanged: () -> Unit
) : RecyclerView.Adapter<SplitMemberAdapter.SplitViewHolder>() {

    class SplitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvMemberName)
        val etAmount: EditText = itemView.findViewById(R.id.etAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SplitViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_split_member, parent, false)
        return SplitViewHolder(view)
    }

    override fun onBindViewHolder(holder: SplitViewHolder, position: Int) {
        val member = members[position]
        holder.tvName.text = member.user.name ?: "User"

        if (member.amount == 0.0 && !holder.etAmount.hasFocus()) {
            holder.etAmount.setText("")
            holder.etAmount.hint = "0.00"
        } else {
            if (!holder.etAmount.hasFocus()) {
                holder.etAmount.setText(String.format("%.2f", member.amount))
            }
        }

        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (holder.etAmount.hasFocus()) {
                    val input = s.toString()
                    member.amount = input.toDoubleOrNull() ?: 0.0
                    onAmountChanged()
                }
            }
        }

        holder.etAmount.addTextChangedListener(textWatcher)
    }

    override fun getItemCount() = members.size
}