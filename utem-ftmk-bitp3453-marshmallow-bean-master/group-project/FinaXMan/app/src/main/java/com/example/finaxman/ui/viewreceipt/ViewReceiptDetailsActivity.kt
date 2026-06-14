// ViewReceiptDetailsActivity.kt
package com.example.finaxman.ui.viewreceipt

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.finaxman.R
import com.example.finaxman.api.supabase.SupabaseResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.content.FileProvider
import com.example.finaxman.utils.PdfGenerator
import android.content.Intent

class ViewReceiptDetailsActivity : AppCompatActivity() {

    private lateinit var receiptImage: ImageView
    private lateinit var receiptDescription: TextView
    private lateinit var receiptAmount: TextView
    private lateinit var receiptDate: TextView
    private lateinit var receiptGroup: TextView
    private lateinit var receiptPaidBy: TextView
    private lateinit var downloadButton: Button
    private lateinit var shareButton: Button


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

    private val groupRepository by lazy {
        com.example.finaxman.data.repository.GroupRepository(
            com.example.finaxman.data.remote.GroupRemoteDataSource()
        )
    }

    private val userRemoteDataSource by lazy {
        com.example.finaxman.data.remote.UserRemoteDataSource()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_receipt_details)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            finish()
        }

        bindViews()
        loadReceiptDetails()
    }

    private fun bindViews() {
        receiptImage = findViewById(R.id.receiptImage)
        receiptDescription = findViewById(R.id.receiptDescription)
        receiptAmount = findViewById(R.id.receiptAmount)
        receiptDate = findViewById(R.id.receiptDate)
        receiptGroup = findViewById(R.id.receiptGroup)
        receiptPaidBy = findViewById(R.id.receiptPaidBy)
        downloadButton = findViewById(R.id.downloadButton)
        shareButton = findViewById(R.id.shareButton)
    }

    private fun loadReceiptDetails() {
        val expenseId = intent.getIntExtra("EXPENSE_ID", -1)
        val currentUserId = intent.getIntExtra("USER_ID", -1)
        if (expenseId == -1) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. Get Expense
                val expenseResult = expenseRepository.getExpenseById(expenseId)
                if (expenseResult !is SupabaseResult.Success) {
                    runOnUiThread {
                        Toast.makeText(this@ViewReceiptDetailsActivity, "Expense not found", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val expense = expenseResult.data ?: return@launch

                // 2. Get Receipt
                val receiptsResult = receiptRepository.getReceiptsForExpense(expenseId)
                val receipt = if (receiptsResult is SupabaseResult.Success) {
                    receiptsResult.data.firstOrNull()
                } else {
                    null
                }

                // 3. Get Group Name
                val groupResult = groupRepository.getGroupById(expense.group_id)
                val group = if (groupResult is SupabaseResult.Success) groupResult.data else null

                // 4. Get Payer Name
                val payer = userRemoteDataSource.getUserById(expense.payer_user_id)

                // 5. Get Splits
                val splitsResult = expenseSplitRepository.getSplitsForExpense(expenseId)
                val splits = if (splitsResult is SupabaseResult.Success) splitsResult.data else emptyList()

                val shareDetails = mutableListOf<String>()
                for (split in splits) {
                    val user = userRemoteDataSource.getUserById(split.user_id)
                    val name = if (split.user_id == currentUserId) "You" else (user?.name ?: "Member ${split.user_id}")
                    shareDetails.add("$name: RM ${String.format("%.2f", split.share_amount)}")
                }

                val inputSdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault())
                val dateObj = try {
                    inputSdf.parse(expense.date) ?: java.util.Date()
                } catch (_: Exception) {
                    java.util.Date()
                }

                val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                val dateStr = sdf.format(dateObj)

                val payerName = if (expense.payer_user_id == currentUserId) "You" else (payer?.name ?: "Unknown")

                runOnUiThread {
                    receiptDescription.text = expense.description ?: "No description"
                    receiptAmount.text = String.format("RM %.2f", expense.total_amount)
                    receiptDate.text = dateStr
                    receiptGroup.text = group?.name ?: ""
                    receiptPaidBy.text = "Paid by $payerName"

                    // Populate Split Details
                    val container = findViewById<LinearLayout>(R.id.splitDetailsContainer)
                    container.removeAllViews()

                    val detailsTextBuilder = StringBuilder()
                    detailsTextBuilder.append("Expense: ${expense.description ?: "No description"}\n")
                    detailsTextBuilder.append("Amount: RM ${String.format("%.2f", expense.total_amount)}\n")
                    detailsTextBuilder.append("Date: $dateStr\n")
                    detailsTextBuilder.append("Paid by: $payerName\n\n")
                    detailsTextBuilder.append("Split Details:\n")

                    if (splits.isEmpty()) {
                        val tv = TextView(this@ViewReceiptDetailsActivity)
                        tv.text = "Split information not available for this expense."
                        tv.setTextColor(getColor(R.color.black))
                        container.addView(tv)
                        detailsTextBuilder.append("N/A")
                    } else {
                        shareDetails.forEach { detail ->
                            val tv = TextView(this@ViewReceiptDetailsActivity)
                            tv.text = detail
                            tv.setTextColor(getColor(R.color.black))
                            tv.textSize = 14f
                            tv.setPadding(0, 4, 0, 4)
                            container.addView(tv)
                            detailsTextBuilder.append("$detail\n")
                        }
                    }

                    if (receipt != null) {
                        val imageUrl = receipt.image_url ?: receipt.image_path
                        if (imageUrl.isNotEmpty()) {
                            loadReceiptImage(imageUrl)
                        } else {
                             receiptImage.visibility = android.view.View.GONE
                        }
                    } else {
                        receiptImage.visibility = android.view.View.GONE
                    }

                    // Setup share button
                    shareButton.setOnClickListener {
                        sharePdf(expense, dateStr, payerName, group, shareDetails, receipt)
                    }

                    // Setup download button
                    downloadButton.setOnClickListener {
                        downloadPdf(expense, dateStr, payerName, group, shareDetails, receipt)
                    }
                }

            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ViewReceiptDetailsActivity, "Error loading details: ${e.toString()}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun sharePdf(
        expense: com.example.finaxman.data.entity.Expense,
        dateStr: String,
        payerName: String,
        group: com.example.finaxman.data.entity.Group?,
        shareDetails: List<String>,
        receipt: com.example.finaxman.data.entity.Receipt?
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = receipt?.image_url?.let {
                PdfGenerator.loadBitmapFromUrl(it)
            }

            val file = PdfGenerator.generateReceiptPdf(
                context = this@ViewReceiptDetailsActivity,
                expense = expense,
                dateStr = dateStr,
                payerName = payerName,
                group = group,
                shareDetails = shareDetails,
                receipt = receipt,
                receiptImage = bitmap
            )

            if (file == null) {
                runOnUiThread {
                    Toast.makeText(this@ViewReceiptDetailsActivity, "PDF failed", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val uri = FileProvider.getUriForFile(
                this@ViewReceiptDetailsActivity,
                "${packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Expense Receipt")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            runOnUiThread {
                startActivity(Intent.createChooser(shareIntent, "Share PDF via"))
            }
        }
    }


    private fun loadReceiptImage(urlString: String) {
        receiptImage.visibility = android.view.View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // If it's a content URI (local), use ContentResolver
                if (urlString.startsWith("content://")) {
                    val uri = android.net.Uri.parse(urlString)
                    val inputStream = contentResolver.openInputStream(uri)
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    runOnUiThread {
                        receiptImage.setImageBitmap(bitmap)
                    }
                } else {
                    // Check if it is a full URL or just a filename
                    val finalUrlString = if (urlString.startsWith("http")) {
                        urlString
                    } else {
                        // Construct public URL for filename
                        "https://toqifwmqkwcuiaxphhok.supabase.co/storage/v1/object/public/receipts/$urlString"
                    }

                    val url = java.net.URL(finalUrlString)
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.doInput = true
                    connection.connect()
                    val input = connection.inputStream
                    val bitmap = android.graphics.BitmapFactory.decodeStream(input)
                    runOnUiThread {
                        receiptImage.setImageBitmap(bitmap)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ViewReceiptDetailsActivity, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun downloadPdf(
        expense: com.example.finaxman.data.entity.Expense,
        dateStr: String,
        payerName: String,
        group: com.example.finaxman.data.entity.Group?,
        shareDetails: List<String>,
        receipt: com.example.finaxman.data.entity.Receipt?
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = receipt?.image_url?.let {
                PdfGenerator.loadBitmapFromUrl(it)
            }

            val file = PdfGenerator.generateReceiptPdf(
                context = this@ViewReceiptDetailsActivity,
                expense = expense,
                dateStr = dateStr,
                payerName = payerName,
                group = group,
                shareDetails = shareDetails,
                receipt = receipt,
                receiptImage = bitmap
            )

            runOnUiThread {
                if (file != null) {
                    Toast.makeText(
                        this@ViewReceiptDetailsActivity,
                        "PDF saved to Downloads",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this@ViewReceiptDetailsActivity,
                        "Failed to generate PDF",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

}