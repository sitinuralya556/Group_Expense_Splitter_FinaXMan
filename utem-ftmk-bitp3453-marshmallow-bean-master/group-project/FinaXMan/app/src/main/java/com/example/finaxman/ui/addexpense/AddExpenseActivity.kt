package com.example.finaxman.ui.addexpense

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.databinding.ActivityAddExpenseBinding
import com.example.finaxman.R
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Expense
import com.example.finaxman.data.entity.ExpenseSplit
import com.example.finaxman.ui.ImageCaptureActivity
import com.example.finaxman.ui.adapter.SplitMemberAdapter
import com.example.finaxman.utils.DatePickerHelper
import com.example.finaxman.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.finaxman.model.SplitMember
import java.text.SimpleDateFormat
import java.util.*

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddExpenseBinding

    private var currentImageUri: Uri? = null
    private var splitAdapter: SplitMemberAdapter? = null
    private val splitMembers = mutableListOf<SplitMember>()

    // Repositories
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
    private val receiptRepository by lazy {
        com.example.finaxman.data.repository.ReceiptRepository(
            this,
            com.example.finaxman.data.remote.ReceiptRemoteDataSource()
        )
    }
    private val userRemoteDataSource by lazy {
        com.example.finaxman.data.remote.UserRemoteDataSource()
    }
    private val groupRepository by lazy {
        com.example.finaxman.data.repository.GroupRepository(
            com.example.finaxman.data.remote.GroupRemoteDataSource()
        )
    }

    private val receiptLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val uriString = result.data?.getStringExtra("receipt_uri")
                if (uriString != null) {
                    val receiptUri = Uri.parse(uriString)
                    currentImageUri = receiptUri
                    binding.receiptThumbnail.setImageURI(receiptUri)
                    binding.receiptThumbnail.visibility = View.VISIBLE
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }

        setupUI()
        loadMembers()
    }

    private fun setupUI() {
        // Set default date to today
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        binding.dateInput.setText(sdf.format(Date()))

        DatePickerHelper.attachDatePicker(this, binding.dateInput)

        // Set initial split method to equal
        binding.splitEqually.isChecked = true
        binding.customSplitSection.visibility = View.GONE

        binding.splitEqually.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                binding.customSplitSection.visibility = View.GONE
                if (splitMembers.isNotEmpty()) {
                    calculateEqualSplit()
                }
            }
        }

        binding.splitCustom.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                binding.customSplitSection.visibility = View.VISIBLE
                updateSplitCalculations()
            }
        }

        binding.attachReceiptSection.setOnClickListener {
            val intent = Intent(this, ImageCaptureActivity::class.java)
            receiptLauncher.launch(intent)
        }

        binding.amountInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                updateSplitCalculations()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding.saveExpenseButton.setOnClickListener {
            saveExpense()
        }
    }

    private fun loadMembers() {
        val groupId = intent.getIntExtra("GROUP_ID", -1)
        val currentUserId = intent.getIntExtra("USER_ID", -1)

        if (groupId == -1 || currentUserId == -1) {
            Toast.makeText(this, "Error loading group details", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. Get Group Members
                val membersResult = groupMemberRepository.getMembersForGroup(groupId)

                if (membersResult is SupabaseResult.Success) {
                    // 2. Fetch User details
                    val users = mutableListOf<com.example.finaxman.data.entity.User>()
                    membersResult.data.forEach { member ->
                        val user = userRemoteDataSource.getUserById(member.user_id)
                        if (user != null) users.add(user)
                    }

                    // 3. Prepare Split List
                    splitMembers.clear()
                    users.forEach { user ->
                        splitMembers.add(SplitMember(user, 0.0))
                    }

                    runOnUiThread {

                        // Update Spinner
                        val memberNames = mutableListOf<String>()
                        var selectedIndex = 0
                        users.forEachIndexed { index, user ->
                            val name = if (user.user_id == currentUserId) {
                                "You (${user.name ?: "User"})"
                            } else {
                                user.name ?: "User ${user.user_id}"
                            }
                            memberNames.add(name)
                            if (user.user_id == currentUserId) selectedIndex = index
                        }

                        val spinnerAdapter = ArrayAdapter(
                            this@AddExpenseActivity,
                            android.R.layout.simple_spinner_item,
                            memberNames
                        )
                        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        binding.paidBySpinner.adapter = spinnerAdapter
                        binding.paidBySpinner.setSelection(selectedIndex)

                        // Update RecyclerView
                        splitAdapter = SplitMemberAdapter(splitMembers) {
                            updateSplitCalculations()
                        }
                        binding.rvSplitMembers.layoutManager = LinearLayoutManager(this@AddExpenseActivity)
                        binding.rvSplitMembers.adapter = splitAdapter

                        // Initial split
                        calculateEqualSplit()
                    }
                } else {
                    runOnUiThread {

                        val msg = (membersResult as? SupabaseResult.Error)?.message ?: "Unknown error"
                        Toast.makeText(
                            this@AddExpenseActivity,
                            "Failed to load members: $msg",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Error loading members: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun calculateEqualSplit() {
        val totalAmount = binding.amountInput.text.toString().toDoubleOrNull() ?: 0.0
        val memberCount = splitMembers.size

        if (memberCount > 0) {
            val equalShare = totalAmount / memberCount
            splitMembers.forEachIndexed { index, splitMember ->
                splitMembers[index] = splitMember.copy(amount = equalShare)
            }
            splitAdapter?.notifyDataSetChanged()
            updateSplitCalculations()
        }
    }

    private fun updateSplitCalculations() {
        val totalAmount = binding.amountInput.text.toString().toDoubleOrNull() ?: 0.0
        var allocated = 0.0
        splitMembers.forEach { allocated += it.amount }
        val remaining = totalAmount - allocated

        binding.customSplitAllocated.text = String.format("Allocated: RM %.2f", allocated)

        if (Math.abs(remaining) < 0.01) {
            binding.customSplitRemaining.setTextColor(getColor(R.color.finax_green))
            binding.customSplitRemaining.text = "All allocated correctly"
        } else if (remaining > 0) {
            binding.customSplitRemaining.setTextColor(getColor(R.color.redAccent))
            binding.customSplitRemaining.text = String.format("Remaining: RM %.2f left", remaining)
        } else {
            binding.customSplitRemaining.setTextColor(getColor(R.color.redAccent))
            binding.customSplitRemaining.text = String.format("Over allocated: RM %.2f", Math.abs(remaining))
        }
    }

    private fun saveExpense() {
        val description = binding.descriptionInput.text.toString().trim()
        val amountStr = binding.amountInput.text.toString().trim()
        val dateStr = binding.dateInput.text.toString().trim()

        if (description.isEmpty() || amountStr.isEmpty() || dateStr.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val totalAmount = amountStr.toDoubleOrNull() ?: 0.0
        if (totalAmount <= 0) {
            Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        val groupId = intent.getIntExtra("GROUP_ID", -1)
        val currentUserId = intent.getIntExtra("USER_ID", -1)

        if (groupId == -1 || currentUserId == -1) {
            Toast.makeText(this, "Invalid group or user", Toast.LENGTH_SHORT).show()
            return
        }

        val dateIsoString = try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateStr) ?: Date()

            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            isoFormat.format(date)
        } catch (e: Exception) {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        }

        // Get selected payer
        val selectedPayerIndex = binding.paidBySpinner.selectedItemPosition
        val paidByUserId = if (selectedPayerIndex >= 0 && selectedPayerIndex < splitMembers.size) {
            splitMembers[selectedPayerIndex].user.user_id ?: currentUserId
        } else {
            currentUserId
        }

        val category = "General"
        val isCustomSplit = binding.splitCustom.isChecked
        val splitMethod = if (isCustomSplit) "custom" else "equal"

        // Validate Custom Split
        if (isCustomSplit) {
            var allocated = 0.0
            splitMembers.forEach { allocated += it.amount }
            if (Math.abs(totalAmount - allocated) > 0.01) {
                Toast.makeText(this, "Total amount must match allocated split", Toast.LENGTH_SHORT).show()
                return
            }
        }

        binding.saveExpenseButton.isEnabled = false
        binding.saveExpenseButton.text = "Saving..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. Insert Expense
                val expense = Expense(
                    group_id = groupId,
                    category = category,
                    date = dateIsoString,
                    total_amount = totalAmount,
                    description = description,
                    split_method = splitMethod,
                    payer_user_id = paidByUserId
                )

                val expenseResult = expenseRepository.insertExpense(expense)

                if (expenseResult is SupabaseResult.Success) {
                    val savedExpense = expenseResult.data
                    val expenseId = savedExpense.expense_id ?: -1

                    if (expenseId > 0) {
                        // 2. Insert Splits
                        val splits = mutableListOf<ExpenseSplit>()
                        val memberCount = splitMembers.size

                        if (memberCount > 0) {
                            if (isCustomSplit) {
                                splitMembers.forEach { member ->
                                    if (member.amount > 0) {
                                        splits.add(ExpenseSplit(
                                            expense_id = expenseId,
                                            user_id = member.user.user_id ?: -1,
                                            share_amount = member.amount
                                        ))
                                    }
                                }
                            } else {
                                // Equal Split
                                val equalShare = totalAmount / memberCount
                                splitMembers.forEach { member ->
                                    splits.add(ExpenseSplit(
                                        expense_id = expenseId,
                                        user_id = member.user.user_id ?: -1,
                                        share_amount = equalShare
                                    ))
                                }
                            }

                            val splitsResult = expenseSplitRepository.insertExpenseSplits(splits)

                            if (splitsResult is SupabaseResult.Error) {
                                runOnUiThread {
                                    Toast.makeText(this@AddExpenseActivity, "Failed to save splits: ${splitsResult.message}", Toast.LENGTH_SHORT).show()
                                }
                                return@launch
                            }
                        }

                        // 3. Save Receipt
                        val uri = currentImageUri
                        if (uri != null) {
                            try {
                                val receiptResult = receiptRepository.saveReceipt(uri, expenseId)
                                if (receiptResult is SupabaseResult.Error) {
                                    println("Failed to save receipt: ${receiptResult.message}")
                                    runOnUiThread {
                                        Toast.makeText(this@AddExpenseActivity, "Receipt Error: ${receiptResult.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }

                        // 4. Send notifications to group members (except payer)
                        try {
                            val membersResult = groupMemberRepository.getMembersForGroup(groupId)
                            val groupResult = groupRepository.getGroupById(groupId)

                            if (membersResult is SupabaseResult.Success &&
                                groupResult is SupabaseResult.Success) {

                                val group = groupResult.data
                                membersResult.data.forEach { member ->
                                    // Notify everyone EXCEPT the person who just added the expense
                                    if (member.user_id != paidByUserId) {
                                        NotificationHelper.triggerNotification(
                                            member.user_id,
                                            groupId,
                                            "New expense: $description (RM $totalAmount) added to ${group?.name ?: "group"}"
                                        )
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace() // Don't fail expense saving if notification fails
                        }

                        runOnUiThread {
                            Toast.makeText(this@AddExpenseActivity, "Expense saved successfully!", Toast.LENGTH_SHORT).show()
                            val resultIntent = Intent()
                            resultIntent.putExtra("EXPENSE_ADDED", true)
                            setResult(Activity.RESULT_OK, resultIntent)
                            finish()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@AddExpenseActivity, "Failed to save expense", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    runOnUiThread {
                        val errorMessage = if (expenseResult is SupabaseResult.Error) {
                            expenseResult.message
                        } else {
                            "Failed to save expense"
                        }
                        Toast.makeText(this@AddExpenseActivity, errorMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@AddExpenseActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                runOnUiThread {
                    binding.saveExpenseButton.isEnabled = true
                    binding.saveExpenseButton.text = "Save Expense"
                }
            }
        }
    }
}