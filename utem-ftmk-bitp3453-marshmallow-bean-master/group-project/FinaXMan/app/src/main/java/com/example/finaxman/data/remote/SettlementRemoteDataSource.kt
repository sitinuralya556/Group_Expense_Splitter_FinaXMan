package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.Settlement
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SettlementRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertSettlement(settlement: Settlement): Settlement = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .insert(settlement) {
                select(Columns.list(
                    "settlement_id", "group_id", "expense_id", "sender_user_id",
                    "receiver_user_id", "amount", "status", "created_at"
                ))
            }
            .decodeSingle<Settlement>()
    }

    suspend fun updateSettlement(settlement: Settlement) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .update({
                set("status", settlement.status)
                set("amount", settlement.amount)
            }) {
                filter { eq("settlement_id", settlement.settlement_id ?: -1) }
            }
    }

    suspend fun getPendingApprovals(userId: Int): List<Settlement> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .select {
                filter {
                    eq("receiver_user_id", userId)
                    eq("status", "PENDING")
                }
            }
            .decodeList<Settlement>()
    }

    suspend fun getApprovedSettlements(groupId: Int): List<Settlement> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .select {
                filter {
                    eq("group_id", groupId)
                    eq("status", "APPROVED")
                }
            }
            .decodeList<Settlement>()
    }

    suspend fun getApprovedPaymentsForExpense(
        expenseId: Int,
        senderId: Int,
        receiverId: Int
    ): List<Settlement> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .select {
                filter {
                    eq("expense_id", expenseId)
                    eq("sender_user_id", senderId)
                    eq("receiver_user_id", receiverId)
                    eq("status", "APPROVED")
                }
            }
            .decodeList<Settlement>()
    }

    suspend fun countPendingBetweenUsers(
        senderId: Int,
        receiverId: Int,
        groupId: Int
    ): Int = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENTS)
            .select {
                filter {
                    eq("sender_user_id", senderId)
                    eq("receiver_user_id", receiverId)
                    eq("group_id", groupId)
                    eq("status", "PENDING")
                }
            }
            .decodeList<Settlement>()
            .size
    }
}