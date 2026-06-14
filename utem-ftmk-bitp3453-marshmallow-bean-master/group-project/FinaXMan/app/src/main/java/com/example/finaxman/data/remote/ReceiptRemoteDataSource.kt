// File: com/example/finaxman/data/remote/ReceiptRemoteDataSource.kt
package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.Receipt
import com.example.finaxman.data.entity.ReceiptInsertDto
import com.example.finaxman.model.ReceiptWithExpense
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.finaxman.data.entity.Expense
import com.example.finaxman.data.entity.GroupMember

class ReceiptRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertReceipt(receipt: Receipt): Receipt = withContext(Dispatchers.IO) {
        val insertDto = ReceiptInsertDto(
            expense_id = receipt.expense_id,
            image_path = receipt.image_path,
            image_url = receipt.image_url
        )

        client
            .from(SupabaseTables.RECEIPTS)
            .insert(insertDto) {
                select(Columns.list("receipt_id", "expense_id", "image_path", "image_url"))
            }
            .decodeSingle()
    }

    suspend fun getReceiptsForExpense(expenseId: Int): List<Receipt> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.RECEIPTS)
            .select {
                filter { eq("expense_id", expenseId) }
            }
            .decodeList()
    }

    suspend fun getReceiptsForUser(userId: Int): List<Receipt> =
        withContext(Dispatchers.IO) {

            val memberships = client.from(SupabaseTables.GROUP_MEMBERS)
                .select { filter { eq("user_id", userId) } }
                .decodeList<GroupMember>()

            val receipts = mutableListOf<Receipt>()

            for (member in memberships) {
                val expenses = client.from(SupabaseTables.EXPENSES)
                    .select { filter { eq("group_id", member.group_id) } }
                    .decodeList<Expense>()

                for (expense in expenses) {
                    val expenseReceipts = client.from(SupabaseTables.RECEIPTS)
                        .select { filter { eq("expense_id", expense.expense_id!!) } }
                        .decodeList<Receipt>()

                    receipts.addAll(expenseReceipts)
                }
            }

            receipts
        }

    suspend fun getReceiptsWithExpensesForUser(userId: Int): List<ReceiptWithExpense> =
        withContext(Dispatchers.IO) {

            val memberships = client.from(SupabaseTables.GROUP_MEMBERS)
                .select { filter { eq("user_id", userId) } }
                .decodeList<GroupMember>()

            val result = mutableListOf<ReceiptWithExpense>()

            for (member in memberships) {

                val group = client.from(SupabaseTables.GROUPS)
                    .select { filter { eq("group_id", member.group_id) } }
                    .decodeSingleOrNull<com.example.finaxman.data.entity.Group>()

                val groupName = group?.name ?: "Unknown Group"

                val expenses = client.from(SupabaseTables.EXPENSES)
                    .select { filter { eq("group_id", member.group_id) } }
                    .decodeList<Expense>()

                for (expense in expenses) {

                    val receipt = client
                        .from(SupabaseTables.RECEIPTS)
                        .select { filter { eq("expense_id", expense.expense_id!!) } }
                        .decodeSingleOrNull<Receipt>()   // nullable

                    result.add(
                        ReceiptWithExpense(
                            receipt = receipt,   // may be null
                            expense = expense,
                            groupName = groupName
                        )
                    )
                }
            }

            result
        }
}