@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.finaxman.databinding.ActivityForgotPasswordBinding
import com.example.finaxman.data.remote.UserRemoteDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val userRemoteDataSource = UserRemoteDataSource()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.parseColor("#1F1F1F")
        window.navigationBarColor = Color.parseColor("#1F1F1F")

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnReset.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val newPassword = binding.etNewPassword.text.toString()

            if (email.isEmpty() || newPassword.isEmpty()) {
                showDialog("Missing Fields", "Please fill all fields.")
                return@setOnClickListener
            }

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // 1. Get user by email to find the ID
                    val existingUser = userRemoteDataSource.getUserByEmail(email)

                    if (existingUser != null) {
                        // 2. Update using the ID
                        val updatedUser = userRemoteDataSource.updatePassword(existingUser.user_id, newPassword)

                        runOnUiThread {
                            if (updatedUser != null) {
                                showDialog("Success", "Password updated successfully!") {
                                    finish()
                                }
                            } else {
                                showDialog("Error", "Failed to update password. Check database permissions.")
                            }
                        }
                    } else {
                        runOnUiThread {
                             showDialog("Error", "Email not found.")
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        showDialog("Error", e.message ?: "Failed to update password.")
                    }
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
            .create()
            .show()
    }
}