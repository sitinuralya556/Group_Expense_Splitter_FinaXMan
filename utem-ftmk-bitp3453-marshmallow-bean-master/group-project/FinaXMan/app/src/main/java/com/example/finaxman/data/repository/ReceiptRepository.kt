package com.example.finaxman.data.repository

import android.content.Context
import android.net.Uri
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Receipt
import com.example.finaxman.data.remote.ReceiptRemoteDataSource
import com.example.finaxman.data.remote.StorageRemoteDataSource
import com.example.finaxman.model.ReceiptWithExpense

class ReceiptRepository(
    private val context: Context? = null,
    private val remote: ReceiptRemoteDataSource = ReceiptRemoteDataSource(),
    private val storage: StorageRemoteDataSource = StorageRemoteDataSource()
) {

    suspend fun saveReceipt(uri: Uri, expenseId: Int): SupabaseResult<String> {
        return try {
            context?.let {
                val (imagePath, imageUrl) = storage.uploadReceipt(it, uri)
                val receipt = Receipt(
                    expense_id = expenseId,
                    image_path = imagePath,
                    image_url = imageUrl
                )
                val savedReceipt = remote.insertReceipt(receipt)
                SupabaseResult.Success(savedReceipt.image_url ?: savedReceipt.image_path)
            } ?: SupabaseResult.Error("Context is null")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to save receipt")
        }
    }

    suspend fun getReceiptsForExpense(expenseId: Int): SupabaseResult<List<Receipt>> {
        return try {
            val result = remote.getReceiptsForExpense(expenseId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch receipts")
        }
    }

    suspend fun getReceiptsForUser(userId: Int): SupabaseResult<List<ReceiptWithExpense>> {
        return try {
            val result = remote.getReceiptsWithExpensesForUser(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch user receipts")
        }
    }
}