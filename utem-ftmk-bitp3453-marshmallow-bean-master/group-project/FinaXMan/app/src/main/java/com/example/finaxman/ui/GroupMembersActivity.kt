// GroupMembersActivity.kt
package com.example.finaxman.ui

import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.GroupMember
import com.example.finaxman.databinding.ActivityGroupMembersBinding
import com.example.finaxman.ui.adapter.GroupMembersAdapter
import com.example.finaxman.utils.NotificationHelper
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GroupMembersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupMembersBinding
    private lateinit var adapter: GroupMembersAdapter

    private lateinit var sessionManager: SessionManager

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
    private val userRemoteDataSource by lazy {
        com.example.finaxman.data.remote.UserRemoteDataSource()
    }

    private var groupId = -1
    private var ownerId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupMembersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager.getInstance(this)
        groupId = intent.getIntExtra("GROUP_ID", -1)

        setupRecycler()
        loadMembers()

        binding.btnAddMember.setOnClickListener {
            showAddMemberDialog()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupRecycler() {
        adapter = GroupMembersAdapter(
            mutableListOf(),
            onRemove = { member -> confirmRemove(member) }
        )

        binding.rvMembers.layoutManager = LinearLayoutManager(this)
        binding.rvMembers.adapter = adapter
    }

    private fun loadMembers() {
        CoroutineScope(Dispatchers.IO).launch {
            // 1. Fetch group to find the Creator (Owner)
            val groupResult = groupRepository.getGroupById(groupId)
            when (groupResult) {
                is SupabaseResult.Success -> {
                    groupResult.data?.let { group ->
                        ownerId = group.creator_user_id

                        // 2. Fetch all members and map to User objects
                        val membersResult = groupMemberRepository.getMembersForGroup(groupId)
                        when (membersResult) {
                            is SupabaseResult.Success -> {
                                val users = membersResult.data.mapNotNull { gm ->
                                    userRemoteDataSource.getUserById(gm.user_id)
                                }

                                // 3. SORTING LOGIC: Owner goes to the top
                                val sortedList = users.sortedByDescending { it.user_id == ownerId }

                                runOnUiThread {
                                    // 4. Sync the UI with the sorted list
                                    adapter.updateData(
                                        sortedList,
                                        ownerId,
                                        sessionManager.getUserId()
                                    )
                                }
                            }
                            is SupabaseResult.Error -> {
                                runOnUiThread {
                                    showDialog("Error", membersResult.message)
                                }
                            }
                        }
                    }
                }
                is SupabaseResult.Error -> {
                    runOnUiThread {
                        showDialog("Error", groupResult.message)
                    }
                }
            }
        }
    }

    private fun showAddMemberDialog() {
        val input = EditText(this)
        input.hint = "Enter member email"

        AlertDialog.Builder(this)
            .setTitle("Add Member")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val email = input.text.toString().trim()
                if (email.isNotEmpty()) {
                    addMemberByEmail(email)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addMemberByEmail(email: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val user = userRemoteDataSource.getUserByEmail(email)

            if (user == null) {
                runOnUiThread { showDialog("User Not Found", "This email is not registered.") }
                return@launch
            }

            val existsResult = groupMemberRepository.isMemberExists(groupId, user.user_id ?: -1)
            when (existsResult) {
                is SupabaseResult.Success -> {
                    if (existsResult.data) {
                        runOnUiThread {
                            showDialog("Already a Member", "${user.name} is already in this group.")
                        }
                        return@launch
                    }

                    // 1. Persist to Database
                    val insertResult = groupMemberRepository.insertMember(
                        GroupMember(
                            group_id = groupId,
                            user_id = user.user_id ?: -1,
                            joined_at = java.text.SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss",
                                java.util.Locale.getDefault()
                            ).format(java.util.Date())
                        )
                    )

                    when (insertResult) {
                        is SupabaseResult.Success -> {
                            // 2. Trigger Notification
                            val groupResult = groupRepository.getGroupById(groupId)
                            when (groupResult) {
                                is SupabaseResult.Success -> {
                                    groupResult.data?.let { group ->
                                        NotificationHelper.triggerNotification(
                                            user.user_id!!,
                                            groupId,
                                            "You were added to the group: ${group.name}"
                                        )

                                    }
                                }
                                is SupabaseResult.Error -> {
                                    // Handle error silently
                                    runOnUiThread {
                                        showDialog("Error", groupResult.message)
                                    }
                                }
                            }

                            // 3. Reload UI
                            loadMembers()
                        }
                        is SupabaseResult.Error -> {
                            runOnUiThread {
                                showDialog("Error", insertResult.message)
                            }
                        }
                    }
                }
                is SupabaseResult.Error -> {
                    runOnUiThread {
                        showDialog("Error", existsResult.message)
                    }
                }
            }
        }
    }

    private fun confirmRemove(member: com.example.finaxman.data.entity.User) {
        val userId = sessionManager.getUserId()
        // Double check: Only owner can remove others, and cannot remove themselves
        if (userId != ownerId || member.user_id == ownerId) return

        AlertDialog.Builder(this)
            .setTitle("Remove Member")
            .setMessage("Remove ${member.name} from group?")
            .setPositiveButton("Remove") { _, _ ->
                CoroutineScope(Dispatchers.IO).launch {
                    val result = groupMemberRepository.removeMember(groupId, member.user_id ?: -1)
                    runOnUiThread {
                        when (result) {
                            is SupabaseResult.Success -> {
                                loadMembers()
                            }
                            is SupabaseResult.Error -> {
                                showDialog("Error", result.message)
                            }
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}