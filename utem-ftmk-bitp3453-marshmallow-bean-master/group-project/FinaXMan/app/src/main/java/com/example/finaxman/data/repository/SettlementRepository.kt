package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Settlement
import com.example.finaxman.data.remote.SettlementRemoteDataSource

class SettlementRepository(private val remote: SettlementRemoteDataSource) {

    suspend fun insertSettlement(settlement: Settlement): SupabaseResult<Settlement> {
        return try {
            val result = remote.insertSettlement(settlement)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to create settlement")
        }
    }

    suspend fun updateSettlement(settlement: Settlement): SupabaseResult<Unit> {
        return try {
            remote.updateSettlement(settlement)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to update settlement")
        }
    }

    suspend fun getPendingApprovals(userId: Int): SupabaseResult<List<Settlement>> {
        return try {
            val result = remote.getPendingApprovals(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch pending approvals")
        }
    }

    suspend fun countPendingBetweenUsers(
        senderId: Int,
        receiverId: Int,
        groupId: Int
    ): SupabaseResult<Int> {
        return try {
            val result = remote.countPendingBetweenUsers(senderId, receiverId, groupId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to count pending settlements")
        }
    }

    suspend fun getApprovedSettlements(groupId: Int): SupabaseResult<List<Settlement>> {
        return try {
            val result = remote.getApprovedSettlements(groupId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch approved settlements")
        }
    }

    suspend fun getApprovedPaymentsForExpense(
        expenseId: Int,
        senderId: Int,
        receiverId: Int
    ): SupabaseResult<List<Settlement>> {
        return try {
            val result = remote.getApprovedPaymentsForExpense(expenseId, senderId, receiverId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch approved payments")
        }
    }
}