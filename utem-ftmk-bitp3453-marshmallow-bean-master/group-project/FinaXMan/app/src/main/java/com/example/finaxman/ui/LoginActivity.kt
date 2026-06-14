@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.finaxman.MainActivity
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.databinding.ActivityLoginBinding
import com.example.finaxman.utils.SessionManager
import com.example.finaxman.viewmodel.UserViewModel
import kotlinx.coroutines.launch
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.TextPaint
import android.view.View

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val userViewModel: UserViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager.getInstance(this)

        // Auto redirect if already logged in
        if (sessionManager.isLoggedIn()) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra("USER_ID", sessionManager.getUserId())
            )
            finish()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.parseColor("#1F1F1F")
        window.navigationBarColor = Color.parseColor("#1F1F1F")

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                showDialog("Missing Fields", "Please enter your email and password.")
                return@setOnClickListener
            }

            userViewModel.login(email, password)
        }

        binding.tvForgot.setOnClickListener {
            startActivity(
                Intent(this@LoginActivity, ForgotPasswordActivity::class.java)
            )
        }

        lifecycleScope.launch {
            userViewModel.loginState.collect { result ->
                when (result) {
                    is SupabaseResult.Success -> {
                        val user = result.data
                        val userId = user.user_id ?: return@collect

                        sessionManager.saveLogin(userId)

                        startActivity(
                            Intent(this@LoginActivity, MainActivity::class.java)
                                .putExtra("USER_ID", userId)
                        )
                        finish()
                    }

                    is SupabaseResult.Error -> {
                        showDialog("Login Failed", result.message)
                    }

                    null -> Unit
                }
            }
        }

        val text = "Don't have an account? Sign up"
        val spannable = SpannableString(text)

        val start = text.indexOf("Sign up")
        val end = start + "Sign up".length

        // Color "Sign up" blue
        spannable.setSpan(
            ForegroundColorSpan(Color.BLUE),
            start,
            end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // Make only "Sign up" clickable
        spannable.setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    startActivity(Intent(this@LoginActivity, RegisterActivity::class.java))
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

        binding.tvSignup.text = spannable
        binding.tvSignup.movementMethod = LinkMovementMethod.getInstance()
        binding.tvSignup.highlightColor = Color.TRANSPARENT

    }

    private fun showDialog(title: String, message: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK") { d, _ -> d.dismiss() }
            .show()
    }
}