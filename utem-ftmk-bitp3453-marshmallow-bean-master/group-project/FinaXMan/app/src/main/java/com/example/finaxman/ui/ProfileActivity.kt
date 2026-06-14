// ProfileActivity.kt
@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.finaxman.MainActivity
import com.example.finaxman.R
import com.example.finaxman.databinding.ActivityProfileBinding
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import com.bumptech.glide.Glide

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var sessionManager: SessionManager

    private val userRemoteDataSource by lazy {
        com.example.finaxman.data.remote.UserRemoteDataSource()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            sessionManager = SessionManager.getInstance(this)
            val userId = sessionManager.getUserId()

            if (userId == -1) {
                // Not logged in, redirect
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return
            }

            // Set Active State for Profile Tab
            binding.iconProfile.isSelected = true
            binding.tvProfile.isSelected = true

            // Set loading state
            binding.tvProfileName.text = "Loading..."
            binding.tvProfileEmail.text = "Please wait..."

            loadUserFromSupabase(userId)

            // Load notification settings separately to avoid blocking
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val user = userRemoteDataSource.getUserById(userId)
                    withContext(Dispatchers.Main) {
                        binding.switchNotification.isChecked =
                            user?.notification_enabled ?: true
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            setupNavigation()
            setupClicks()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error initializing Profile: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadUserFromSupabase(userId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = userRemoteDataSource.getUserById(userId)
                withContext(Dispatchers.Main) {
                    if (user != null) {
                        binding.tvProfileName.text = user.name ?: "No Name"
                        binding.tvProfileName.setTextColor(android.graphics.Color.BLACK)
                        binding.tvProfileEmail.text = user.email

                        // Safe Image Loading
                        user.avatar_url?.let { urlString ->
                            if (urlString.isNotEmpty()) {
                                loadAvatar(urlString)
                            } else {
                                binding.imgAvatar.setImageResource(R.drawable.ic_profile)
                            }
                        }
                    } else {
                        binding.tvProfileName.text = "User not found"
                        binding.tvProfileEmail.text = ""
                        Toast.makeText(this@ProfileActivity, "User data not found", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    binding.tvProfileName.text = "Error"
                    binding.tvProfileEmail.text = "Could not load profile"
                    Toast.makeText(this@ProfileActivity, "Load failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadAvatar(avatarUrl: String?) {
        if (avatarUrl.isNullOrEmpty()) {
            binding.imgAvatar.setImageResource(R.drawable.ic_profile)
            return
        }

        Glide.with(this)
            .load(avatarUrl)
            .placeholder(R.drawable.ic_profile)
            .error(R.drawable.ic_profile)
            .circleCrop()
            .into(binding.imgAvatar)
    }


    private fun setupClicks() {
        binding.rowEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivityForResult(intent, 100)
        }

        binding.rowHelp.setOnClickListener {
            val intent = Intent(this, HelpTabsActivity::class.java)
            startActivity(intent)
        }

        binding.rowAbout.setOnClickListener {
            val intent = Intent(this, AboutActivity::class.java)
            startActivity(intent)
        }

        binding.switchNotification.setOnCheckedChangeListener { _, isChecked ->
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val userId = sessionManager.getUserId()
                    if (userId != -1) {
                        val user = userRemoteDataSource.getUserById(userId)
                        if (user != null) {
                            val updatedUser = user.copy(notification_enabled = isChecked)
                            userRemoteDataSource.updateUser(updatedUser)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        binding.bellContainer.setOnClickListener {
            val intent = Intent(this, NotificationActivity::class.java)
            startActivityForResult(intent, 200)
        }

        binding.btnLogout.setOnClickListener {
            sessionManager.logout()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        updateBadgeCount()
    }

    private fun setupNavigation() {
        binding.iconHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("USER_ID", sessionManager.getUserId())
            startActivity(intent)
            overridePendingTransition(0, 0)
            finish()
        }

        binding.iconReceipt.setOnClickListener {
            val intent = Intent(this, AllReceiptsActivity::class.java)
            intent.putExtra("USER_ID", sessionManager.getUserId()) // Use SessionManager
            startActivity(intent)
            overridePendingTransition(0, 0)
            finish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == Activity.RESULT_OK) {
            val userId = sessionManager.getUserId()
            if (userId != -1) {
                loadUserFromSupabase(userId)
            }
        }
        if (requestCode == 200 && resultCode == Activity.RESULT_OK) {
            updateBadgeCount()
        }
    }

    private fun updateBadgeCount() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val userId = sessionManager.getUserId()
                if (userId != -1) {
                    // Instantiating here to ensure scope validity
                    val notificationRemote = com.example.finaxman.data.remote.NotificationRemoteDataSource()
                    val notificationRepository = com.example.finaxman.data.repository.NotificationRepository(notificationRemote)
                    
                    // Count unread notifications
                    val result = notificationRepository.countUnreadNotifications(userId)

                    withContext(Dispatchers.Main) {
                         when (result) {
                            is com.example.finaxman.api.supabase.SupabaseResult.Success -> {
                                val unreadCount = result.data
                                if (unreadCount > 0) {
                                    binding.tvBadge.text = unreadCount.toString()
                                    binding.tvBadge.visibility = View.VISIBLE
                                } else {
                                    binding.tvBadge.visibility = View.GONE
                                }
                            }
                            else -> {
                                binding.tvBadge.visibility = View.GONE
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Ignore badge errors to prevent crash
            }
        }
    }
}