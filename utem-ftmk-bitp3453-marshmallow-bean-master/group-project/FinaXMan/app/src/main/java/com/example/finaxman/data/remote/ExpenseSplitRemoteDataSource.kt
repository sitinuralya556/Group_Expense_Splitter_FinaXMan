package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.ExpenseSplit
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.finaxman.data.entity.Expense

class ExpenseSplitRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertExpenseSplit(split: ExpenseSplit): ExpenseSplit =
        withContext(Dispatchers.IO) {
            client.from(SupabaseTables.EXPENSE_SPLITS)
                .insert(split) { select() }
                .decodeSingle<ExpenseSplit>()
        }

    suspend fun insertExpenseSplits(splits: List<ExpenseSplit>): List<ExpenseSplit> =
        withContext(Dispatchers.IO) {
            splits.map { split ->
                client.from(SupabaseTables.EXPENSE_SPLITS)
                    .insert(split) { select() }
                    .decodeSingle<ExpenseSplit>()
            }
        }

    suspend fun getSplitsForExpense(expenseId: Int): List<ExpenseSplit> =
        withContext(Dispatchers.IO) {
            client.from(SupabaseTables.EXPENSE_SPLITS)
                .select { filter { eq("expense_id", expenseId) } }
                .decodeList<ExpenseSplit>()
        }

    suspend fun getSplitsBetweenUsersInGroup(
        debtorId: Int,
        creditorId: Int,
        groupId: Int
    ): List<ExpenseSplit> = withContext(Dispatchers.IO) {
        // First get all expenses in the group
        val expenses = client.from(SupabaseTables.EXPENSES)
            .select { filter { eq("group_id", groupId) } }
            .decodeList<Expense>()

        val result = mutableListOf<ExpenseSplit>()

        for (expense in expenses) {
            // Check if this expense is paid by creditor and has debtor as split
            if (expense.payer_user_id == creditorId) {
                val splits = getSplitsForExpense(expense.expense_id!!)
                splits.forEach { split ->
                    if (split.user_id == debtorId) {
                        result.add(split)
                    }
                }
            }
        }

        result
    }
}