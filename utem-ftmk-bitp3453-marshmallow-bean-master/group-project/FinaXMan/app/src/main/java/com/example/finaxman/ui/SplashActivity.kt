@file:Suppress("DEPRECATION")

package com.example.finaxman.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.finaxman.MainActivity
import com.example.finaxman.R
import com.example.finaxman.utils.SessionManager

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        window.statusBarColor = getColor(R.color.finax_black)
        window.navigationBarColor = getColor(R.color.finax_black)

        val sessionManager = SessionManager.getInstance(this)

        Handler(Looper.getMainLooper()).postDelayed({

            if (sessionManager.isLoggedIn() && sessionManager.getUserId() != -1) {
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("USER_ID", sessionManager.getUserId())
                startActivity(intent)
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
            }

            finish()

        }, 2500)
    }
}
