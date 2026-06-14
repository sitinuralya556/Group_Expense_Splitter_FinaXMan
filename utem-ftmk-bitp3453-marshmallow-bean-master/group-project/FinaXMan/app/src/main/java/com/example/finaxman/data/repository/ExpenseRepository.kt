package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Expense
import com.example.finaxman.data.remote.ExpenseRemoteDataSource

class ExpenseRepository(private val remote: ExpenseRemoteDataSource) {

    suspend fun insertExpense(expense: Expense): SupabaseResult<Expense> {
        return try {
            val result = remote.insertExpense(expense)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to add expense")
        }
    }

    suspend fun getExpensesForGroup(groupId: Int): SupabaseResult<List<Expense>> {
        return try {
            val result = remote.getExpensesForGroup(groupId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch expenses")
        }
    }

    suspend fun getExpenseById(expenseId: Int): SupabaseResult<Expense?> {
        return try {
            val result = remote.getExpenseById(expenseId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch expense")
        }
    }
}