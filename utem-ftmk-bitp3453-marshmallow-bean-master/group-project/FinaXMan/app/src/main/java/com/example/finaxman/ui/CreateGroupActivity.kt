// CreateGroupActivity.kt
package com.example.finaxman.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.R
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Group
import com.example.finaxman.data.entity.GroupMember
import com.example.finaxman.databinding.ActivityCreateGroupBinding
import com.example.finaxman.ui.adapter.SelectedMemberAdapter
import com.example.finaxman.utils.NotificationHelper
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import com.example.finaxman.model.SelectedMember

class CreateGroupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateGroupBinding
    private lateinit var memberAdapter: SelectedMemberAdapter

    private val memberUiList = mutableListOf<SelectedMember>()
    private val selectedMemberIds = mutableSetOf<Int>()

    private var creatorUserId: Int = -1
    private lateinit var sessionManager: SessionManager

    // Repositories
    private val userRepository by lazy {
        com.example.finaxman.data.repository.UserRepository(
            com.example.finaxman.data.remote.UserRemoteDataSource()
        )
    }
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCreateGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager.getInstance(this)
        creatorUserId = sessionManager.getUserId()

        if (creatorUserId == -1) {
            showDialog("Session Error", "User session is invalid.")
            finish()
            return
        }

        setupUI()
        setupRecycler()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }

        binding.etStartDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, y, m, d -> binding.etStartDate.setText("$d/${m + 1}/$y") },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        ArrayAdapter.createFromResource(
            this,
            R.array.group_types,
            android.R.layout.simple_spinner_item
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spGroupType.adapter = it
        }

        binding.btnAddMembers.setOnClickListener { showAddMemberDialog() }
        binding.btnCreateGroup.setOnClickListener { createGroup() }
    }

    private fun setupRecycler() {
        memberAdapter = SelectedMemberAdapter(memberUiList) { member ->
            confirmRemoveMember(member)
        }

        binding.rvSelectedMembers.layoutManager = LinearLayoutManager(this)
        binding.rvSelectedMembers.adapter = memberAdapter
    }

    private fun showAddMemberDialog() {
        val input = android.widget.EditText(this).apply {
            hint = "Enter member email"
        }

        AlertDialog.Builder(this)
            .setTitle("Add Member")
            .setMessage("Enter user's registered email")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val email = input.text.toString().trim()
                if (email.isEmpty()) {
                    showDialog("Invalid Email", "Email cannot be empty.")
                    return@setPositiveButton
                }
                findAndAddMember(email)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun findAndAddMember(email: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = userRepository.getUserByEmail(email)
            runOnUiThread {
                when (result) {
                    is SupabaseResult.Success -> {
                        val user = result.data
                        when {
                            user.user_id == creatorUserId -> {
                                showDialog("Invalid Member", "You are already included.")
                            }
                            selectedMemberIds.contains(user.user_id ?: -1) -> {
                                showDialog("Duplicate Member", "This member is already added.")
                            }
                            else -> {
                                selectedMemberIds.add(user.user_id ?: -1)
                                memberUiList.add(
                                    SelectedMember(
                                        userId = user.user_id ?: -1,
                                        name = user.name ?: "Unknown",
                                        email = user.email
                                    )
                                )
                                memberAdapter.notifyDataSetChanged()
                            }
                        }
                    }
                    is SupabaseResult.Error -> {
                        showDialog("User Not Found", "This email is not registered.")
                    }
                }
            }
        }
    }

    private fun confirmRemoveMember(member: SelectedMember) {
        AlertDialog.Builder(this)
            .setTitle("Remove Member")
            .setMessage("Are you sure you want to remove ${member.name}?")
            .setPositiveButton("Remove") { _, _ ->
                memberUiList.remove(member)
                selectedMemberIds.remove(member.userId)
                memberAdapter.notifyDataSetChanged()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createGroup() {
        val name = binding.etGroupName.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val startDate = binding.etStartDate.text.toString().trim()

        if (name.isEmpty()) {
            binding.etGroupName.error = "Group name is required"
            return
        }

        if (binding.spGroupType.selectedItemPosition == 0) {
            showDialog("Missing Info", "Please select a group type.")
            return
        }

        if (startDate.isEmpty()) {
            binding.etStartDate.error = "Start date is required"
            return
        }

        if (selectedMemberIds.size + 1 < 3) {
            showDialog(
                "Not Enough Members",
                "Group must have at least 3 members including you."
            )
            return
        }

        binding.btnCreateGroup.isEnabled = false
        binding.btnCreateGroup.text = "Creating..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Create group
                val group = Group(
                    name = name,
                    description = description.ifEmpty { null },
                    creator_user_id = creatorUserId,
                    created_at = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        Locale.getDefault()
                    ).format(Date())
                )


                val groupResult = groupRepository.insertGroup(group)

                when (groupResult) {
                    is SupabaseResult.Success -> {
                        val createdGroup = groupResult.data
                        val groupId = createdGroup.group_id ?: -1

                        if (groupId != -1) {
                            // Add creator as member
                            groupMemberRepository.insertMember(
                                GroupMember(
                                    group_id = groupId,
                                    user_id = creatorUserId,
                                    joined_at = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                                        .format(Date())
                                )
                            )

                            // Add other members
                            selectedMemberIds.forEach { memberId ->
                                groupMemberRepository.insertMember(
                                    GroupMember(
                                        group_id = groupId,
                                        user_id = memberId,
                                        joined_at = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                                            .format(Date())
                                    )
                                )

                                // Trigger notification
                                NotificationHelper.triggerNotification(
                                    userId = memberId,
                                    groupId = groupId,
                                    message = "You were added to a new group: $name"
                                )
                            }

                            runOnUiThread {
                                showDialog("Success", "Group created successfully.") {
                                    setResult(Activity.RESULT_OK)
                                    finish()
                                }
                            }
                        } else {
                            runOnUiThread {
                                showDialog("Error", "Failed to create group")
                                binding.btnCreateGroup.isEnabled = true
                                binding.btnCreateGroup.text = "Create Group"
                            }
                        }
                    }
                    is SupabaseResult.Error -> {
                        runOnUiThread {
                            showDialog("Error", groupResult.message)
                            binding.btnCreateGroup.isEnabled = true
                            binding.btnCreateGroup.text = "Create Group"
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    showDialog("Error", e.message ?: "Failed to create group")
                    binding.btnCreateGroup.isEnabled = true
                    binding.btnCreateGroup.text = "Create Group"
                }
            }
        }
    }

    private fun showDialog(title: String, message: String, onClose: (() -> Unit)? = null) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK") { d, _ ->
                d.dismiss()
                onClose?.invoke()
            }
            .setCancelable(false)
            .create()
            .show()
    }
}
