package com.example.finaxman.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Settlement
import com.example.finaxman.databinding.ActivityApprovalBinding
import com.example.finaxman.model.SettlementWithNames
import com.example.finaxman.ui.adapter.ApprovalAdapter
import com.example.finaxman.utils.NotificationHelper
import com.example.finaxman.data.repository.SettlementRepository
import com.example.finaxman.data.repository.SettlementItemRepository
import com.example.finaxman.data.remote.SettlementRemoteDataSource
import com.example.finaxman.data.remote.SettlementItemRemoteDataSource
import com.example.finaxman.data.remote.UserRemoteDataSource
import com.example.finaxman.data.repository.GroupRepository
import com.example.finaxman.data.remote.GroupRemoteDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ApprovalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityApprovalBinding
    private lateinit var adapter: ApprovalAdapter
    private var userId: Int = -1

    private val settlementRepository by lazy {
        SettlementRepository(SettlementRemoteDataSource())
    }

    private val settlementItemRepository by lazy {
        SettlementItemRepository(SettlementItemRemoteDataSource())
    }

    private val userRemoteDataSource by lazy {
        UserRemoteDataSource()
    }

    private val groupRepository by lazy {
        GroupRepository(GroupRemoteDataSource())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApprovalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getIntExtra("USER_ID", -1)

        adapter = ApprovalAdapter(emptyList(),
            onApprove = { approveSettlement(it) },
            onReject = { rejectSettlement(it) }
        )

        binding.rvApprovals.layoutManager = LinearLayoutManager(this)
        binding.rvApprovals.adapter = adapter

        loadApprovals()

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun loadApprovals() {
        // Show progress bar before loading
        binding.progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            val result = settlementRepository.getPendingApprovals(userId)

            val displayList = mutableListOf<SettlementWithNames>()

            if (result is SupabaseResult.Success) {
                val pendingSettlements = result.data

                for (settlement in pendingSettlements) {
                    val sender = userRemoteDataSource.getUserById(settlement.sender_user_id)
                    val groupResult = groupRepository.getGroupById(settlement.group_id)

                    val group = if (groupResult is SupabaseResult.Success) groupResult.data else null

                    val senderName = sender?.name ?: "Unknown User"
                    val groupName = group?.name ?: "Unknown Group"

                    displayList.add(
                        SettlementWithNames(
                            settlement = settlement,
                            senderName = senderName,
                            groupName = groupName
                        )
                    )
                }
            }

            runOnUiThread {
                // 🔥 Hide progress bar AFTER data is fully prepared
                binding.progressBar.visibility = View.GONE

                if (result is SupabaseResult.Success) {
                    adapter.updateData(displayList)

                    if (displayList.isEmpty()) {
                        binding.rvApprovals.visibility = View.GONE
                        binding.tvEmptyInbox.text = "No pending items"
                    } else {
                        binding.rvApprovals.visibility = View.VISIBLE
                        binding.tvEmptyInbox.text = "${displayList.size} items"
                    }
                } else if (result is SupabaseResult.Error) {
                    Toast.makeText(
                        this@ApprovalActivity,
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }


    private fun approveSettlement(settlement: Settlement) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1️⃣ Prevent double approval
                val approvedPaymentsResult = settlementRepository.getApprovedPaymentsForExpense(
                    expenseId = settlement.expense_id ?: -1,
                    senderId = settlement.sender_user_id,
                    receiverId = settlement.receiver_user_id
                )

                val approvedPayments = if (approvedPaymentsResult is SupabaseResult.Success) {
                    approvedPaymentsResult.data
                } else {
                    emptyList()
                }

                val totalAlreadyPaid = approvedPayments.sumOf { it.amount }

                if (totalAlreadyPaid >= settlement.amount) {
                    runOnUiThread {
                        Toast.makeText(
                            this@ApprovalActivity,
                            "This payment has already been approved",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@launch
                }

                // 2️⃣ Mark as APPROVED
                settlementRepository.updateSettlement(settlement.copy(status = "APPROVED"))

                // 3️⃣ Insert settlement item (ONLY if linked to specific expense/split)
                // Note: logic in ApprovalActivity previously assumed expense_id == split_id which might be incorrect?
                // But preserving existing logic for now, just checking nullability.
                if (settlement.expense_id != null) {
                    settlementItemRepository.insertSettlementItem(
                        com.example.finaxman.data.entity.SettlementItem(
                            settlement_id = settlement.settlement_id!!,
                            split_id = settlement.expense_id,
                            amount_paid = settlement.amount
                        )
                    )
                }

                // 4️⃣ Trigger notification to sender
                NotificationHelper.triggerNotification(
                    userId = settlement.sender_user_id,
                    groupId = settlement.group_id,
                    message = "Your payment of RM ${String.format("%.2f", settlement.amount)} was APPROVED"
                )

                // 5️⃣ Reload pending approvals
                loadApprovals()

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


    private fun rejectSettlement(settlement: Settlement) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1️⃣ Mark as REJECTED
                settlementRepository.updateSettlement(settlement.copy(status = "REJECTED"))

                // 2️⃣ Trigger notification to sender
                NotificationHelper.triggerNotification(
                    userId = settlement.sender_user_id,
                    groupId = settlement.group_id,
                    message = "Your payment of RM ${String.format("%.2f", settlement.amount)} was REJECTED"
                )

                // 3️⃣ Reload pending approvals
                loadApprovals()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
