package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.SettlementItem
import com.example.finaxman.data.remote.SettlementItemRemoteDataSource

class SettlementItemRepository(private val remote: SettlementItemRemoteDataSource) {

    suspend fun insertSettlementItem(item: SettlementItem): SupabaseResult<SettlementItem> {
        return try {
            val result = remote.insertSettlementItem(item)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to add settlement item")
        }
    }

    suspend fun getTotalPaidForSplit(splitId: Int): SupabaseResult<Double> {
        return try {
            val result = remote.getTotalPaidForSplit(splitId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to get total paid")
        }
    }
}