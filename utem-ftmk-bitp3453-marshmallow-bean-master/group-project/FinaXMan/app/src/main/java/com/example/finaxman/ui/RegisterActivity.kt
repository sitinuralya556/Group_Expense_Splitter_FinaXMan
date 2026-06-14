@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.finaxman.MainActivity
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.databinding.ActivityRegisterBinding
import com.example.finaxman.utils.SessionManager
import com.example.finaxman.viewmodel.UserViewModel
import kotlinx.coroutines.launch
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val userViewModel: UserViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager.getInstance(this)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Status bar matches palette
        window.statusBarColor = Color.parseColor("#1F1F1F")
        window.navigationBarColor = Color.parseColor("#1F1F1F")

        binding.tvLogin.setTextColor(Color.parseColor("#1F1F1F"))

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnRegister.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                showDialog("Missing Fields", "Please fill all fields.")
                return@setOnClickListener
            }

            if (password.length < 6) {
                showDialog("Weak Password", "Password must be at least 6 characters long.")
                return@setOnClickListener
            }

            // Show loading state
            binding.btnRegister.isEnabled = false
            binding.btnRegister.text = "Creating Account..."

            // Start registration
            userViewModel.register(email, password, name)
        }

        val text = "Already have an account? Login"
        val spannable = SpannableString(text)

        val start = text.indexOf("Login")
        val end = start + "Login".length

// Blue color
        spannable.setSpan(
            ForegroundColorSpan(Color.BLUE),
            start,
            end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // Clickable only on "Login"
        spannable.setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    finish() // go back to LoginActivity
                }

                override fun updateDrawState(ds: TextPaint) {
                    ds.color = Color.BLUE
                    ds.isUnderlineText = false
                }
            },
            start,
            end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        binding.tvLogin.text = spannable
        binding.tvLogin.movementMethod = LinkMovementMethod.getInstance()
        binding.tvLogin.highlightColor = Color.TRANSPARENT


        // Observe registration state
        lifecycleScope.launch {
            userViewModel.registerState.collect { result ->
                when (result) {
                    is SupabaseResult.Success -> {
                        val user = result.data

                        // Save login session - Fixed: user.user_id is Int, not Long
                        val userId = user.user_id ?: -1
                        sessionManager.saveLogin(userId)

                        showDialog("Success", "Account created successfully!") {
                            // Navigate to MainActivity
                            startActivity(
                                Intent(this@RegisterActivity, MainActivity::class.java)
                                    .putExtra("USER_ID", userId)
                            )
                            finish()
                        }

                        // Reset button state
                        binding.btnRegister.isEnabled = true
                        binding.btnRegister.text = "Create Account"
                    }

                    is SupabaseResult.Error -> {
                        showDialog("Registration Failed", result.message) {
                            binding.btnRegister.isEnabled = true
                            binding.btnRegister.text = "Create Account"
                        }
                    }

                    null -> {
                        // Reset button if needed
                        binding.btnRegister.isEnabled = true
                        binding.btnRegister.text = "Create Account"
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        userViewModel.clearRegistrationState()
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