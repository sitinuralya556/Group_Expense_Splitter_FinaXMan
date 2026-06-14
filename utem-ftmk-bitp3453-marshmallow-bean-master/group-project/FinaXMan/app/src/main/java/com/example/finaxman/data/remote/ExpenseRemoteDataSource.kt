package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.Expense
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExpenseRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertExpense(expense: Expense): Expense = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.EXPENSES)
            .insert(expense) {
                select(Columns.list(
                    "expense_id", "group_id", "category", "date",
                    "total_amount", "description", "split_method", "payer_user_id"
                ))
            }
            .decodeSingle<Expense>()
    }

    suspend fun getExpensesForGroup(groupId: Int): List<Expense> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.EXPENSES)
            .select {
                filter { eq("group_id", groupId) }
            }
            .decodeList<Expense>()
    }

    suspend fun getExpenseById(expenseId: Int): Expense? = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.EXPENSES)
            .select {
                filter { eq("expense_id", expenseId) }
                limit(1)
            }
            .decodeSingleOrNull<Expense>()
    }
}