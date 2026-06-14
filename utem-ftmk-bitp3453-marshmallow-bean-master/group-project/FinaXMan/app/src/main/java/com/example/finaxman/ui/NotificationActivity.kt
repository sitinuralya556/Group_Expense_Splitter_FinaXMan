@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.databinding.ActivityNotificationBinding
import com.example.finaxman.ui.adapter.NotificationAdapter
import com.example.finaxman.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationBinding
    private lateinit var sessionManager: SessionManager
    private var userId: Int = -1

    private val notificationRepository by lazy {
        com.example.finaxman.data.repository.NotificationRepository(
            com.example.finaxman.data.remote.NotificationRemoteDataSource()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager.getInstance(this)
        userId = sessionManager.getUserId()

        binding.btnBack.setOnClickListener {
            setResult(RESULT_OK)
            finish()
        }

        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        attachSwipeToDelete()

        binding.btnClearAll.setOnClickListener {
            confirmClearAll()
        }

        loadNotifications()
        markAllAsRead()
    }

    private fun loadNotifications() {
        CoroutineScope(Dispatchers.IO).launch {
            val result = notificationRepository.getNotificationsForUser(userId)

            runOnUiThread {
                when (result) {
                    is SupabaseResult.Success -> {
                        val notifications = result.data
                        binding.rvNotifications.adapter = NotificationAdapter(notifications)

                        if (notifications.isEmpty()) {
                            binding.tvEmpty.visibility = View.VISIBLE
                            binding.rvNotifications.visibility = View.GONE
                        } else {
                            binding.tvEmpty.visibility = View.GONE
                            binding.rvNotifications.visibility = View.VISIBLE
                        }
                    }
                    is SupabaseResult.Error -> {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvNotifications.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun markAllAsRead() {
        CoroutineScope(Dispatchers.IO).launch {
            notificationRepository.markAllAsRead(userId)
        }
    }

    private fun confirmClearAll() {
        CoroutineScope(Dispatchers.IO).launch {
            val countResult = notificationRepository.countAllNotifications(userId)

            runOnUiThread {
                when (countResult) {
                    is SupabaseResult.Success -> {
                        if (countResult.data == 0) {
                            AlertDialog.Builder(this@NotificationActivity)
                                .setTitle("Nothing to clear")
                                .setMessage("There are no notifications to delete.")
                                .setPositiveButton("OK", null)
                                .show()
                            return@runOnUiThread
                        }

                        AlertDialog.Builder(this@NotificationActivity)
                            .setTitle("Clear all notifications?")
                            .setMessage("This action cannot be undone.")
                            .setPositiveButton("Yes, clear") { _, _ ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    notificationRepository.deleteAllNotifications(userId)
                                    runOnUiThread {
                                        loadNotifications()
                                        AlertDialog.Builder(this@NotificationActivity)
                                            .setTitle("Done")
                                            .setMessage("All notifications deleted.")
                                            .setPositiveButton("OK", null)
                                            .show()
                                        setResult(RESULT_OK)
                                    }
                                }
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                    is SupabaseResult.Error -> {
                        AlertDialog.Builder(this@NotificationActivity)
                            .setTitle("Error")
                            .setMessage("Failed to count notifications")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun attachSwipeToDelete() {
        val helper = ItemTouchHelper(object :
            ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val adapter = binding.rvNotifications.adapter as NotificationAdapter
                val notification = adapter.getItemAtPosition(position)

                AlertDialog.Builder(this@NotificationActivity)
                    .setTitle("Delete notification?")
                    .setMessage("Remove this notification?")
                    .setPositiveButton("Delete") { _, _ ->
                        CoroutineScope(Dispatchers.IO).launch {
                            notificationRepository.deleteNotification(
                                notification.notification_id ?: -1
                            )
                            runOnUiThread {
                                loadNotifications()
                                AlertDialog.Builder(this@NotificationActivity)
                                    .setTitle("Deleted")
                                    .setMessage("Notification removed.")
                                    .setPositiveButton("OK", null)
                                    .show()
                                setResult(RESULT_OK)
                            }
                        }
                    }
                    .setNegativeButton("Cancel") { _, _ ->
                        loadNotifications()
                    }
                    .show()
            }
        })

        helper.attachToRecyclerView(binding.rvNotifications)
    }

    override fun onDestroy() {
        super.onDestroy()
        setResult(RESULT_OK)
    }
}
