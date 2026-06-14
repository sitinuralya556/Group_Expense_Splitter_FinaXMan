package com.example.finaxman.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import com.example.finaxman.R
import com.example.finaxman.databinding.ActivityHelpTabsBinding

class HelpTabsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHelpTabsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHelpTabsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Back button
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Default view = FAQ
        showFAQ()
        moveUnderlineToFAQ()

        binding.tabFAQ.setOnClickListener {
            showFAQ()
            moveUnderlineToFAQ()
        }

        binding.tabContact.setOnClickListener {
            showContact()
            moveUnderlineToContact()
        }
    }

    private fun showFAQ() {
        val view = LayoutInflater.from(this)
            .inflate(R.layout.layout_faq_content, binding.contentContainer, false)

        binding.contentContainer.removeAllViews()
        binding.contentContainer.addView(view)

        // Enable dropdown behavior
        setupFAQDropdown(view)
    }

    private fun showContact() {
        val view = LayoutInflater.from(this)
            .inflate(R.layout.layout_contact_content, binding.contentContainer, false)

        binding.contentContainer.removeAllViews()
        binding.contentContainer.addView(view)

        // EMAIL
        view.findViewById<View>(R.id.contactEmail).setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@finaxman.com")
            }
            startActivity(emailIntent)
        }

        // PHONE
        view.findViewById<View>(R.id.contactPhone).setOnClickListener {
            val callIntent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:+60176602526")
            }
            startActivity(callIntent)
        }

        // WHATSAPP
        view.findViewById<View>(R.id.contactWhatsapp).setOnClickListener {
            val url = "https://wa.me/60176602526"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }
    }


    private fun setupFAQDropdown(root: View) {

        fun toggle(a: Int) {
            val answer = root.findViewById<View>(a)
            answer.visibility =
                if (answer.visibility == View.GONE) View.VISIBLE else View.GONE
        }

        root.findViewById<View>(R.id.q1).setOnClickListener { toggle(R.id.a1) }
        root.findViewById<View>(R.id.q2).setOnClickListener { toggle(R.id.a2) }
        root.findViewById<View>(R.id.q3).setOnClickListener { toggle(R.id.a3) }
        root.findViewById<View>(R.id.q4).setOnClickListener { toggle(R.id.a4) }
        root.findViewById<View>(R.id.q5).setOnClickListener { toggle(R.id.a5) }
    }

    private fun moveUnderlineToFAQ() {
        val width = resources.displayMetrics.widthPixels / 2

        val params = binding.underline.layoutParams as ViewGroup.MarginLayoutParams
        params.width = width
        params.marginStart = 0
        binding.underline.layoutParams = params

        binding.tabFAQ.setTextColor(0xFF1F1F1F.toInt())
        binding.tabContact.setTextColor(0xFF666666.toInt())
    }

    private fun moveUnderlineToContact() {
        val width = resources.displayMetrics.widthPixels / 2

        val params = binding.underline.layoutParams as ViewGroup.MarginLayoutParams
        params.width = width
        params.marginStart = width
        binding.underline.layoutParams = params

        binding.tabContact.setTextColor(0xFF1F1F1F.toInt())
        binding.tabFAQ.setTextColor(0xFF666666.toInt())
    }
}
