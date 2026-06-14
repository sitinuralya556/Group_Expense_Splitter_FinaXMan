package com.example.finaxman.utils

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.example.finaxman.data.entity.Expense
import com.example.finaxman.data.entity.Group
import com.example.finaxman.data.entity.Receipt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import android.content.ContentValues
import android.provider.MediaStore

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    val bottomMargin = 28f // ~1 cm

    suspend fun generateReceiptPdf(
        context: Context,
        expense: Expense,
        dateStr: String,
        payerName: String,
        group: Group?,
        shareDetails: List<String>,
        receipt: Receipt?,
        receiptImage: Bitmap?
    ): File? = withContext(Dispatchers.IO) {

        try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 10f
            }

            var y = 32f // Reduced from 40f
            val marginX = 32f
            val cardWidth = PAGE_WIDTH - (marginX * 2)

            // Smaller vertical spacing constants
            val lineSpacingSmall = 16f   // Reduced from 20-24f
            val lineSpacingMedium = 20f  // Reduced from 28-32f
            val cardSpacing = 20f        // Reduced from 24f

            /* =========================
               MAIN EXPENSE CARD
            ========================== */
            val mainCardHeight = 140f // Reduced from 220f

            var innerY = y + 24f // Reduced from 40f

            // Amount
            paint.color = Color.parseColor("#9EDC00")
            paint.textSize = 16f
            paint.textAlign = Paint.Align.CENTER
            paint.isFakeBoldText = true
            canvas.drawText(
                "RM ${String.format("%.2f", expense.total_amount)}",
                PAGE_WIDTH / 2f,
                innerY,
                paint
            )

            // Description (closer to amount)
            innerY += lineSpacingMedium // Reduced from 40f
            paint.color = Color.BLACK
            paint.textSize = 12f
            canvas.drawText(
                expense.description ?: "No description",
                PAGE_WIDTH / 2f,
                innerY,
                paint
            )

            // Divider (closer to description)
            innerY += 18f // Reduced from 24f
            paint.strokeWidth = 1f
            paint.color = Color.DKGRAY
            canvas.drawLine(
                marginX + 24f,
                innerY,
                PAGE_WIDTH - marginX - 24f,
                innerY,
                paint
            )

            // Date | Group (closer to divider)
            innerY += lineSpacingSmall // Reduced from 32f
            paint.textSize = 10f
            paint.textAlign = Paint.Align.CENTER
            paint.isFakeBoldText = false

            val dateGroupText =
                "Date: $dateStr   |   Group: ${group?.name ?: "N/A"}"
            canvas.drawText(
                dateGroupText,
                PAGE_WIDTH / 2f,
                innerY,
                paint
            )

            // Paid by (closer to date/group)
            innerY += lineSpacingSmall // Reduced from 28f
            canvas.drawText(
                "Paid by: $payerName",
                PAGE_WIDTH / 2f,
                innerY,
                paint
            )

            y += mainCardHeight + cardSpacing // Reduced spacing between cards

            /* =========================
               SPLIT DETAILS CARD
            ========================== */
            // Reduced card padding
            innerY = y + 24f // Reduced from 36f
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 10f
            paint.isFakeBoldText = true
            canvas.drawText(
                "Split Breakdown",
                marginX + 24f,
                innerY,
                paint
            )

            innerY += 18f // Reduced from 28f
            paint.textSize = 10f
            paint.isFakeBoldText = false

            if (shareDetails.isEmpty()) {
                canvas.drawText(
                    "No split details available",
                    marginX + 24f,
                    innerY,
                    paint
                )
                innerY += lineSpacingSmall
            } else {
                shareDetails.forEach {
                    canvas.drawText(
                        it,
                        marginX + 24f,
                        innerY,
                        paint
                    )
                    innerY += 16f // Reduced from 20f
                }
            }

            y = innerY + cardSpacing // Use calculated Y position instead of fixed card height

            /* =========================
               RECEIPT IMAGE CARD (if exists)
            ========================== */
            if (receiptImage != null) {
                innerY = y + 24f
                if (innerY + receiptImage.height > PAGE_HEIGHT - bottomMargin) {
                    // Scale down image if too tall
                    val availableHeight = PAGE_HEIGHT - bottomMargin - innerY
                    val scale = availableHeight / receiptImage.height.toFloat()
                    val scaledWidth = receiptImage.width * scale
                    val scaledHeight = receiptImage.height * scale
                    val imageLeft = (PAGE_WIDTH - scaledWidth) / 2f
                    canvas.drawBitmap(
                        receiptImage,
                        null,
                        RectF(imageLeft, innerY, imageLeft + scaledWidth, innerY + scaledHeight),
                        null
                    )
                } else {
                    // Draw normally
                    val maxWidth = PAGE_WIDTH - 64f
                    val scale = maxWidth / receiptImage.width.toFloat()
                    val scaledWidth = receiptImage.width * scale
                    val scaledHeight = receiptImage.height * scale
                    val imageLeft = (PAGE_WIDTH - scaledWidth) / 2f
                    canvas.drawBitmap(
                        receiptImage,
                        null,
                        RectF(imageLeft, innerY, imageLeft + scaledWidth, innerY + scaledHeight),
                        null
                    )
                }
            }


            document.finishPage(page)

            val timestamp = SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.getDefault()
            ).format(Date())

            val fileName = "Receipt_${expense.expense_id}_$timestamp.pdf"

            val resolver = context.contentResolver

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS
                )
            }

            val uri = resolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: return@withContext null

            resolver.openOutputStream(uri)?.use { outputStream ->
                document.writeTo(outputStream)
            }

            /* =====================================================
               ALSO SAVE COPY TO CACHE (FOR SHARING)
            ===================================================== */

            val cacheFile = File(context.cacheDir, fileName)
            document.writeTo(FileOutputStream(cacheFile))

            document.close()

            return@withContext cacheFile

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun loadBitmapFromUrl(urlString: String): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val url = java.net.URL(urlString)
                val connection = url.openConnection()
                connection.connect()
                BitmapFactory.decodeStream(connection.getInputStream())
            } catch (_: Exception) {
                null
            }
        }
}