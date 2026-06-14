package com.example.finaxman.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.MainActivity
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.databinding.ActivityAllReceiptsBinding
import com.example.finaxman.ui.adapter.AllReceiptsAdapter
import com.example.finaxman.data.repository.ReceiptRepository
import com.example.finaxman.data.remote.ReceiptRemoteDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.collections.filter
import com.example.finaxman.model.ReceiptWithExpense

class AllReceiptsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAllReceiptsBinding
    private lateinit var adapter: AllReceiptsAdapter

    private var userId: Int = -1

    // 🔹 Full list from DB
    private var allReceipts: List<ReceiptWithExpense> = emptyList()

    private val receiptRepository by lazy {
        ReceiptRepository(this, ReceiptRemoteDataSource())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAllReceiptsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) {
            userId = com.example.finaxman.utils.SessionManager
                .getInstance(this)
                .getUserId()
        }

        binding.iconReceipt.isSelected = true
        binding.tvReceipt.isSelected = true

        setupRecyclerView()
        setupSearchView()
        setupCustomNavigation()
        loadReceipts()
    }

    private fun setupRecyclerView() {
        adapter = AllReceiptsAdapter(emptyList()) { receiptWithExpense ->
            val intent = Intent(
                this,
                com.example.finaxman.ui.viewreceipt.ViewReceiptDetailsActivity::class.java
            )
            intent.putExtra(
                "EXPENSE_ID",
                receiptWithExpense.expense.expense_id ?: -1
            )
            intent.putExtra("USER_ID", userId)
            startActivity(intent)
        }

        binding.rvAllReceipts.layoutManager = LinearLayoutManager(this)
        binding.rvAllReceipts.adapter = adapter
    }

    private fun setupSearchView() {

        // 🔧 Force SearchView text colour
        val searchText =
            binding.searchView.findViewById<android.widget.EditText>(
                androidx.appcompat.R.id.search_src_text
            )

        searchText.setTextColor(android.graphics.Color.BLACK)
        searchText.setHintTextColor(android.graphics.Color.GRAY)

        binding.searchView.setOnQueryTextListener(object :
            SearchView.OnQueryTextListener {

            override fun onQueryTextSubmit(query: String?): Boolean {
                filterReceipts(query)
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterReceipts(newText)
                return true
            }
        })
    }


    private fun filterReceipts(query: String?) {
        if (query.isNullOrBlank()) {
            adapter.updateData(allReceipts)
            return
        }

        val filteredList = allReceipts.filter { item ->
            val expense = item.expense
            val title = expense.description ?: ""
            val category = expense.category
            val amount = expense.total_amount.toString()
            val date = expense.date

            title.contains(query, ignoreCase = true) ||
                    category.contains(query, ignoreCase = true) ||
                    amount.contains(query) ||
                    date.contains(query, ignoreCase = true)
        }

        adapter.updateData(filteredList)
    }


    private fun setupCustomNavigation() {
        binding.iconHome.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra("USER_ID", userId)
            )
            overridePendingTransition(0, 0)
            finish()
        }

        binding.iconReceipt.setOnClickListener {
            loadReceipts()
        }

        binding.iconProfile.setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
                    .putExtra("USER_ID", userId)
            )
            overridePendingTransition(0, 0)
            finish()
        }
    }

    private fun loadReceipts() {
        binding.progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            val result = receiptRepository.getReceiptsForUser(userId)

            runOnUiThread {
                binding.progressBar.visibility = View.GONE

                when (result) {
                    is SupabaseResult.Success -> {
                        allReceipts = result.data
                        adapter.updateData(allReceipts)
                    }

                    is SupabaseResult.Error -> {
                        Toast.makeText(
                            this@AllReceiptsActivity,
                            result.message,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }
}
