package com.example.finaxman.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.databinding.ActivityGroupDetailsBinding
import com.example.finaxman.model.PairBalance
import com.example.finaxman.ui.adapter.ExpenseAdapter
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class GroupDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupDetailsBinding
    private lateinit var expenseAdapter: ExpenseAdapter
    private lateinit var sessionManager: SessionManager

    private var userId: Int = -1
    private var groupId: Int = -1
    private var ownerId: Int = -1

    // Repositories
    private val groupRepository by lazy {
        com.example.finaxman.data.repository.GroupRepository(
            com.example.finaxman.data.remote.GroupRemoteDataSource()
        )
    }
    private val groupMemberRepository by lazy {
        com.example.finaxman.data.repository.GroupMemberRepository(
            com.example.finaxman.data.remote.GroupMemberRemoteDataSource()
        )
    }
    private val expenseRepository by lazy {
        com.example.finaxman.data.repository.ExpenseRepository(
            com.example.finaxman.data.remote.ExpenseRemoteDataSource()
        )
    }
    private val expenseSplitRepository by lazy {
        com.example.finaxman.data.repository.ExpenseSplitRepository(
            com.example.finaxman.data.remote.ExpenseSplitRemoteDataSource()
        )
    }
    private val settlementItemRepository by lazy {
        com.example.finaxman.data.repository.SettlementItemRepository(
            com.example.finaxman.data.remote.SettlementItemRemoteDataSource()
        )
    }
    private val settlementRepository by lazy {
        com.example.finaxman.data.repository.SettlementRepository(
            com.example.finaxman.data.remote.SettlementRemoteDataSource()
        )
    }
    private val userRemoteDataSource by lazy {
        com.example.finaxman.data.remote.UserRemoteDataSource()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager.getInstance(this)
        userId = intent.getIntExtra("USER_ID", -1)
        groupId = intent.getIntExtra("GROUP_ID", -1)

        if (userId == -1 || groupId == -1) {
            finish()
            return
        }

        setupRecyclerView()
        setupClickListeners()
        loadGroupData()
    }

    private fun setupRecyclerView() {
        expenseAdapter = ExpenseAdapter(
            emptyList(),
            userId,
            emptyMap()
        ) { expense ->
            val intent = Intent(
                this,
                com.example.finaxman.ui.viewreceipt.ViewReceiptDetailsActivity::class.java
            ).apply {
                putExtra("EXPENSE_ID", expense.expense_id ?: -1)
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        binding.rvExpenses.layoutManager = LinearLayoutManager(this)
        binding.rvExpenses.adapter = expenseAdapter
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnViewMembers.setOnClickListener {
            val intent = Intent(this, GroupMembersActivity::class.java).apply {
                putExtra("GROUP_ID", groupId)
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        binding.fabAddExpense.setOnClickListener {
            val intent = Intent(
                this,
                com.example.finaxman.ui.addexpense.AddExpenseActivity::class.java
            ).apply {
                putExtra("GROUP_ID", groupId)
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        binding.btnDeleteGroup.setOnClickListener {
            showDeleteDialog()
        }

        binding.btnLeaveGroup.setOnClickListener {
            showLeaveDialog()
        }

        binding.btnViewDetails.setOnClickListener {
            showGroupDetails()
        }
    }

    private fun loadGroupData() {
        CoroutineScope(Dispatchers.IO).launch {
            // Load group info
            val groupResult = groupRepository.getGroupById(groupId)
            val membersResult = groupMemberRepository.getMembersForGroup(groupId)
            val expensesResult = expenseRepository.getExpensesForGroup(groupId)

            runOnUiThread {
                // Set group info
                if (groupResult is SupabaseResult.Success) {
                    groupResult.data?.let { group ->
                        binding.tvGroup.text = group.name
                        ownerId = group.creator_user_id

                        // Show appropriate buttons
                        if (userId == ownerId) {
                            binding.btnDeleteGroup.visibility = View.VISIBLE
                            binding.btnLeaveGroup.visibility = View.GONE
                        } else {
                            binding.btnDeleteGroup.visibility = View.GONE
                            binding.btnLeaveGroup.visibility = View.VISIBLE
                        }
                    }
                }

                // Set member count
                if (membersResult is SupabaseResult.Success) {
                    binding.tvMembersCount.text = "${membersResult.data.size} members"
                }

                // Set expenses
                if (expensesResult is SupabaseResult.Success) {
                    val expenses = expensesResult.data
                    expenseAdapter.updateData(expenses.sortedByDescending { it.date })

                    // Build user map for expense adapter
                    val userMap = mutableMapOf<Int, String>()
                    if (membersResult is SupabaseResult.Success) {
                        membersResult.data.forEach { member ->
                            CoroutineScope(Dispatchers.IO).launch {
                                val user = userRemoteDataSource.getUserById(member.user_id)
                                if (user != null) {
                                    userMap[member.user_id] = user.name ?: "User ${member.user_id}"
                                    runOnUiThread {
                                        expenseAdapter.updateUserMap(userMap)
                                    }
                                }
                            }
                        }
                    }

                    // Calculate total amount
                    val totalAmount = expenses.sumOf { it.total_amount }
                    binding.tvTotalExpenses.text = String.format(Locale.getDefault(), "RM %.2f", totalAmount)

                    if (expenses.isEmpty()) {
                        binding.tvEmptyState.visibility = View.VISIBLE
                        binding.rvExpenses.visibility = View.GONE
                    } else {
                        binding.tvEmptyState.visibility = View.GONE
                        binding.rvExpenses.visibility = View.VISIBLE
                    }
                } else {
                    val msg = (expensesResult as? SupabaseResult.Error)?.message ?: "Failed to load expenses"
                    Toast.makeText(this@GroupDetailsActivity, msg, Toast.LENGTH_SHORT).show()
                }

                // Load balances
                loadBalanceData()
            }
        }
    }

    private fun loadBalanceData() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Get all expenses for the group
                val expensesResult = expenseRepository.getExpensesForGroup(groupId)
                if (expensesResult !is SupabaseResult.Success) return@launch

                val expenses = expensesResult.data
                val balances = mutableListOf<PairBalance>()

                // Calculate balances for each expense
                for (expense in expenses) {
                    val splitsResult = expenseSplitRepository.getSplitsForExpense(expense.expense_id ?: -1)
                    if (splitsResult !is SupabaseResult.Success) continue

                    val splits = splitsResult.data
                    for (split in splits) {
                        // Skip if payer is also the debtor (they don't owe themselves)
                        if (split.user_id == expense.payer_user_id) continue

                        // Get total paid for this split
                        val totalPaidResult = settlementItemRepository.getTotalPaidForSplit(split.split_id ?: -1)
                        val paidAmount = if (totalPaidResult is SupabaseResult.Success) {
                            totalPaidResult.data
                        } else {
                            0.0
                        }

                        val remaining = split.share_amount - paidAmount
                        if (remaining > 0.01) {
                            balances.add(
                                PairBalance(
                                    debtorId = split.user_id,
                                    payerId = expense.payer_user_id,
                                    remaining = remaining
                                )
                            )
                        }
                    }
                }

                // Add Settlements (General Payment or Specific) as negative debt
                val approvedSettlementsResult = settlementRepository.getApprovedSettlements(groupId)
                if (approvedSettlementsResult is SupabaseResult.Success) {
                    val settlements = approvedSettlementsResult.data
                    for (settlement in settlements) {
                         // Sender paid Receiver -> Negative debt from Sender to Receiver
                         balances.add(
                            PairBalance(
                                debtorId = settlement.sender_user_id,
                                payerId = settlement.receiver_user_id,
                                remaining = -settlement.amount
                            )
                        )
                    }
                }

                // Merge duplicate balances
                val mergedBalances = mergePairBalances(balances)

                // Get user names
                val membersResult = groupMemberRepository.getMembersForGroup(groupId)
                if (membersResult !is SupabaseResult.Success) return@launch

                val userMap = mutableMapOf<Int, String>()
                for (member in membersResult.data) {
                    val user = userRemoteDataSource.getUserById(member.user_id)
                    if (user != null) {
                        userMap[member.user_id] = user.name ?: "User ${member.user_id}"
                    }
                }

                runOnUiThread {
                    renderPairBalances(mergedBalances, userMap)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun mergePairBalances(raw: List<PairBalance>): List<PairBalance> {
        val netMap = mutableMapOf<String, Double>()
        val idsMap = mutableMapOf<String, Pair<Int, Int>>()

        for (b in raw) {
            val minId = kotlin.math.min(b.debtorId, b.payerId)
            val maxId = kotlin.math.max(b.debtorId, b.payerId)
            val key = "${minId}_${maxId}"
            idsMap[key] = Pair(minId, maxId)

            val currentAmount = if (b.debtorId == minId) b.remaining else -b.remaining
            netMap[key] = (netMap[key] ?: 0.0) + currentAmount
        }

        val result = mutableListOf<PairBalance>()
        for ((key, netAmount) in netMap) {
            if (kotlin.math.abs(netAmount) < 0.01) continue
            val (id1, id2) = idsMap[key]!!
            
            if (netAmount > 0) {
                result.add(PairBalance(id1, id2, netAmount))
            } else {
                result.add(PairBalance(id2, id1, -netAmount))
            }
        }
        return result
    }

    private fun renderPairBalances(
        balances: List<PairBalance>,
        userMap: Map<Int, String>
    ) {
        val container = binding.containerBalances
        container.removeAllViews()

        if (balances.isEmpty()) {
            val emptyView = android.widget.TextView(this)
            return
        }

        for (balance in balances) {
            val view = layoutInflater.inflate(com.example.finaxman.R.layout.item_balance_row, container, false)
            val tvLabel = view.findViewById<android.widget.TextView>(com.example.finaxman.R.id.tvLabel)
            val tvAmount = view.findViewById<android.widget.TextView>(com.example.finaxman.R.id.tvAmount)

            if (balance.debtorId == userId) {
                // User owes someone
                val payerName = userMap[balance.payerId] ?: "User ${balance.payerId}"
                tvLabel.text = "You owe $payerName"
                tvLabel.setTextColor(android.graphics.Color.WHITE)
                tvAmount.text = String.format(Locale.getDefault(), "-RM %.2f", balance.remaining)
                tvAmount.setTextColor(androidx.core.content.ContextCompat.getColor(this, com.example.finaxman.R.color.redAccent))
                
                // Click row to pay uses custom dialog
                view.setOnClickListener {
                    showCustomSettleDialog(balance, payerName, true)
                }
                container.addView(view)

            } else if (balance.payerId == userId) {
                // Someone owes user
                val debtorName = userMap[balance.debtorId] ?: "User ${balance.debtorId}"
                tvLabel.text = "$debtorName owes you"
                tvLabel.setTextColor(android.graphics.Color.GRAY)
                tvAmount.text = String.format(Locale.getDefault(), "+RM %.2f", balance.remaining)
                // Use a darker green as requested
                tvAmount.setTextColor(android.graphics.Color.parseColor("#2E7D32")) 
                
                // Not clickable as per user request
                view.setOnClickListener(null)
                view.isClickable = false
                container.addView(view)
            }
        }
    }

    private fun showCustomSettleDialog(balance: PairBalance, otherName: String, isPaying: Boolean) {
        val bottomSheet = PayBottomSheetDialog().apply {
            arguments = Bundle().apply {
                putInt("DEBTOR_ID", balance.debtorId)
                putInt("PAYER_ID", balance.payerId)
                putInt("GROUP_ID", groupId)
                putDouble("MAX_AMOUNT", balance.remaining)
                putString("PAYER_NAME", otherName)
            }
        }
        bottomSheet.onPaymentSuccess = {
            loadBalanceData()
        }
        bottomSheet.show(supportFragmentManager, "PayBottomSheet")
    }



    private fun showDeleteDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Group")
            .setMessage("Delete this group permanently? Note: Group must have no expenses.")
            .setPositiveButton("Delete") { _, _ ->
                deleteGroup()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteGroup() {
        CoroutineScope(Dispatchers.IO).launch {
            // Check if group has expenses first
            val expensesResult = expenseRepository.getExpensesForGroup(groupId)
            if (expensesResult is SupabaseResult.Success && expensesResult.data.isNotEmpty()) {
                runOnUiThread {
                    androidx.appcompat.app.AlertDialog.Builder(this@GroupDetailsActivity)
                        .setTitle("Cannot Delete")
                        .setMessage("Group has existing expenses. Clear expenses first.")
                        .setPositiveButton("OK", null)
                        .show()
                }
                return@launch
            }

            // Get group and delete
            val groupResult = groupRepository.getGroupById(groupId)
            if (groupResult is SupabaseResult.Success) {
                groupResult.data?.let { group ->
                    val deleteResult = groupRepository.deleteGroup(group)
                    runOnUiThread {
                        if (deleteResult is SupabaseResult.Success) {
                            finish()
                        } else {
                            androidx.appcompat.app.AlertDialog.Builder(this@GroupDetailsActivity)
                                .setTitle("Error")
                                .setMessage("Failed to delete group")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                }
            }
        }
    }

    private fun showLeaveDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Leave Group")
            .setMessage("Are you sure you want to leave this group?")
            .setPositiveButton("Leave") { _, _ ->
                leaveGroup()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun leaveGroup() {
        CoroutineScope(Dispatchers.IO).launch {
            val result = groupMemberRepository.removeMember(groupId, userId)
            runOnUiThread {
                if (result is SupabaseResult.Success) {
                    finish()
                } else {
                    androidx.appcompat.app.AlertDialog.Builder(this@GroupDetailsActivity)
                        .setTitle("Error")
                        .setMessage("Failed to leave group")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }

    private fun showGroupDetails() {
        CoroutineScope(Dispatchers.IO).launch {
            val groupResult = groupRepository.getGroupById(groupId)
            runOnUiThread {
                if (groupResult is SupabaseResult.Success) {
                    groupResult.data?.let { group ->
                        val dateStr = SimpleDateFormat(
                            "dd MMM yyyy",
                            Locale.getDefault()
                        ).format(java.util.Date())

                        androidx.appcompat.app.AlertDialog.Builder(this@GroupDetailsActivity)
                            .setTitle("Group Details")
                            .setMessage(
                                "Created on: $dateStr\n\nDescription:\n${group.description ?: "None"}"
                            )
                            .setPositiveButton("Close", null)
                            .show()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadGroupData()
    }
}