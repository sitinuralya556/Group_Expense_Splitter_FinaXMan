package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.SettlementItem
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.finaxman.data.entity.Settlement

class SettlementItemRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertSettlementItem(item: SettlementItem): SettlementItem = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.SETTLEMENT_ITEMS)
            .insert(item) {
                select()
            }
            .decodeSingle<SettlementItem>()
    }

    suspend fun getTotalPaidForSplit(splitId: Int): Double =
        withContext(Dispatchers.IO) {
            val settlements = client.from(SupabaseTables.SETTLEMENTS)
                .select { filter { eq("status", "APPROVED") } }
                .decodeList<Settlement>()

            var total = 0.0

            for (settlement in settlements) {
                val items = client.from(SupabaseTables.SETTLEMENT_ITEMS)
                    .select {
                        filter {
                            eq("split_id", splitId)
                            eq("settlement_id", settlement.settlement_id!!)
                        }
                    }
                    .decodeList<SettlementItem>()

                total += items.sumOf { it.amount_paid }
            }

            total
        }

    suspend fun getApprovedTotalForShare(shareId: Int): Double = withContext(Dispatchers.IO) {
        getTotalPaidForSplit(shareId)
    }
}