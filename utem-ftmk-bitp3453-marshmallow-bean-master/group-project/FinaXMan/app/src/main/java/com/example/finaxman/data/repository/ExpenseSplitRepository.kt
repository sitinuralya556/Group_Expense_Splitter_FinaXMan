package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.ExpenseSplit
import com.example.finaxman.data.remote.ExpenseSplitRemoteDataSource

class ExpenseSplitRepository(private val remote: ExpenseSplitRemoteDataSource) {

    suspend fun insertExpenseSplits(splits: List<ExpenseSplit>): SupabaseResult<List<ExpenseSplit>> {
        return try {
            val result = remote.insertExpenseSplits(splits)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to add splits")
        }
    }

    suspend fun getSplitsForExpense(expenseId: Int): SupabaseResult<List<ExpenseSplit>> {
        return try {
            val result = remote.getSplitsForExpense(expenseId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch splits")
        }
    }
}