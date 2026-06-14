@file:Suppress("DEPRECATION")

package com.example.finaxman

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.data.entity.Group
import com.example.finaxman.databinding.ActivityMainBinding
import com.example.finaxman.ui.*
import com.example.finaxman.ui.adapter.GroupAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var groupAdapter: GroupAdapter
    private var userId: Int = -1
    private var fullGroupsList: List<Group> = emptyList()
    private var groupTotalsMap: Map<Int, Double> = emptyMap()

    // Repositories
    private val groupRepository by lazy {
        com.example.finaxman.data.repository.GroupRepository(
            com.example.finaxman.data.remote.GroupRemoteDataSource()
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
    private val settlementRepository by lazy {
        com.example.finaxman.data.repository.SettlementRepository(
            com.example.finaxman.data.remote.SettlementRemoteDataSource()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) {
            showDialog("Session Error", "User session is invalid.")
            finish()
            return
        }

        // Default selected = Home
        binding.iconHome.isSelected = true
        binding.tvHome.isSelected = true

        setupRecyclerView()
        setupSearch()
        loadUserName()
        loadGroups()
        updateNotificationDot()

        // ➕ Add Group
        binding.btnAddGroup.setOnClickListener {
            val intent = Intent(this, CreateGroupActivity::class.java).apply {
                putExtra("USER_ID", userId)
            }
            startActivityForResult(intent, 300)
        }

        // 🔔 Inbox
        binding.iconNotification.setOnClickListener {
            val intent = Intent(this, ApprovalActivity::class.java).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
        }

        // ⬇ Bottom Navigation
        binding.iconReceipt.setOnClickListener {
            val intent = Intent(this, AllReceiptsActivity::class.java).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
            overridePendingTransition(0, 0)
            finish()
        }

        binding.iconProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                putExtra("USER_ID", userId)
            }
            startActivity(intent)
            overridePendingTransition(0, 0)
            finish()
        }
    }

    // ================= Search =================

    private fun setupSearch() {

        // 🔧 Force SearchView text color to BLACK
        val searchText =
            binding.searchView.findViewById<android.widget.EditText>(
                androidx.appcompat.R.id.search_src_text
            )

        searchText.setTextColor(android.graphics.Color.BLACK)
        searchText.setHintTextColor(android.graphics.Color.GRAY)

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                filterList(newText)
                return true
            }
        })
    }


    private fun filterList(query: String?) {
        val filtered = if (query.isNullOrBlank()) {
            fullGroupsList
        } else {
            fullGroupsList.filter {
                it.name.contains(query, ignoreCase = true)
            }
        }

        groupAdapter.updateData(filtered, groupTotalsMap)

        if (filtered.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.rvGroups.visibility = View.GONE
            binding.activeGroupsHeader.visibility = View.GONE
        } else {
            binding.tvEmptyState.visibility = View.GONE
            binding.rvGroups.visibility = View.VISIBLE
            binding.activeGroupsHeader.visibility = View.VISIBLE
        }
    }

    // ================= Lifecycle =================

    override fun onResume() {
        super.onResume()
        loadGroups()
        updateNotificationDot()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 300 && resultCode == Activity.RESULT_OK) {
            loadGroups()
        }
    }

    // ================= RecyclerView =================

    private fun setupRecyclerView() {
        groupAdapter = GroupAdapter(emptyList(), emptyMap()) { group ->
            startActivity(
                Intent(this, GroupDetailsActivity::class.java).apply {
                    putExtra("USER_ID", userId)
                    putExtra("GROUP_ID", group.group_id)
                }
            )
        }

        binding.rvGroups.layoutManager = LinearLayoutManager(this)
        binding.rvGroups.adapter = groupAdapter
    }

    // ================= Data Load =================

    private fun loadUserName() {
        CoroutineScope(Dispatchers.IO).launch {
            val userRemoteDataSource = com.example.finaxman.data.remote.UserRemoteDataSource()
            val user = userRemoteDataSource.getUserById(userId)

            runOnUiThread {
                binding.tvHello.text = "Hello, ${user?.name ?: "User"}"
            }
        }
    }

    private fun loadGroups() {
        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val groupsResult = groupRepository.getGroupsForUser(userId)

            when (groupsResult) {
                is com.example.finaxman.api.supabase.SupabaseResult.Success -> {
                    val groups = groupsResult.data

                    var totalYouOwe = 0.0
                    var totalOwedToYou = 0.0
                    val totals = mutableMapOf<Int, Double>()

                    groups.forEach { group ->
                        val groupId = group.group_id ?: return@forEach

                        // 1️⃣ Expenses for group
                        val expensesResult = expenseRepository.getExpensesForGroup(groupId)
                        if (expensesResult !is com.example.finaxman.api.supabase.SupabaseResult.Success) return@forEach

                        val expenses = expensesResult.data
                        totals[groupId] = expenses.sumOf { it.total_amount }

                        // 2️⃣ Settlements for group (Approved only)
                        val settlementsResult = settlementRepository.getApprovedSettlements(groupId)
                        val approvedSettlements = if (settlementsResult is com.example.finaxman.api.supabase.SupabaseResult.Success) {
                            settlementsResult.data
                        } else emptyList()

                        // Calculate Pairs for this group
                        val balances = mutableListOf<com.example.finaxman.model.PairBalance>()

                        expenses.forEach { expense ->
                            val expenseId = expense.expense_id ?: return@forEach

                            val splitsResult = expenseSplitRepository.getSplitsForExpense(expenseId)
                            if (splitsResult !is com.example.finaxman.api.supabase.SupabaseResult.Success) return@forEach
                            val splits = splitsResult.data

                            for (split in splits) {
                                if (split.user_id == expense.payer_user_id) continue
                                
                                // Add pure debt (positive)
                                balances.add(
                                    com.example.finaxman.model.PairBalance(
                                        debtorId = split.user_id,
                                        payerId = expense.payer_user_id,
                                        remaining = split.share_amount
                                    )
                                )
                            }
                        }

                        // Add General Settlements (Appoved Payments)
                        // Payment reduces debt, so we add it as a negative balance entry
                        for (s in approvedSettlements) {
                            balances.add(
                                com.example.finaxman.model.PairBalance(
                                    debtorId = s.sender_user_id,
                                    payerId = s.receiver_user_id,
                                    remaining = -s.amount
                                )
                            )
                        }

                        // Merge Pairs
                        val netMap = mutableMapOf<String, Double>()
                        val idsMap = mutableMapOf<String, Pair<Int, Int>>()

                        for (b in balances) {
                            val minId = kotlin.math.min(b.debtorId, b.payerId)
                            val maxId = kotlin.math.max(b.debtorId, b.payerId)
                            val key = "${minId}_${maxId}"
                            idsMap[key] = Pair(minId, maxId)

                            val currentAmount = if (b.debtorId == minId) b.remaining else -b.remaining
                            netMap[key] = (netMap[key] ?: 0.0) + currentAmount
                        }

                        for ((key, netAmount) in netMap) {
                            if (kotlin.math.abs(netAmount) < 0.01) continue
                            val (id1, id2) = idsMap[key]!!
                            
                            if (netAmount > 0) {
                                // id1 owes id2
                                if (id1 == userId) totalYouOwe += netAmount
                                if (id2 == userId) totalOwedToYou += netAmount
                            } else {
                                // id2 owes id1 (amount is negative, so use -netAmount to get positive debt)
                                val positiveAmt = -netAmount
                                if (id2 == userId) totalYouOwe += positiveAmt
                                if (id1 == userId) totalOwedToYou += positiveAmt
                            }
                        }
                    }

                    val totalBalance = totalOwedToYou - totalYouOwe

                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        fullGroupsList = groups
                        groupTotalsMap = totals

                        binding.tvTotalBalance.text = "RM %.2f".format(totalBalance)
                        binding.tvYouOwe.text = "RM %.2f".format(totalYouOwe)
                        binding.tvOwedToYou.text = "RM %.2f".format(totalOwedToYou)

                        binding.tvTotalBalance.setTextColor(
                            if (totalBalance >= 0)
                                getColor(R.color.finax_green)
                            else
                                getColor(R.color.redAccent)
                        )

                        filterList(binding.searchView.query.toString())
                    }
                }

                is com.example.finaxman.api.supabase.SupabaseResult.Error -> {
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        showDialog("Error", groupsResult.message)
                    }
                }
            }
        }
    }

    private fun updateNotificationDot() {
        CoroutineScope(Dispatchers.IO).launch {
            val result = settlementRepository.getPendingApprovals(userId)

            runOnUiThread {
                when (result) {
                    is com.example.finaxman.api.supabase.SupabaseResult.Success -> {
                        binding.viewNotificationDot.visibility =
                            if (result.data.isNotEmpty()) View.VISIBLE else View.GONE
                    }
                    else -> {
                        binding.viewNotificationDot.visibility = View.GONE
                    }
                }
            }
        }
    }

    // ================= Utils =================

    private fun showDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}