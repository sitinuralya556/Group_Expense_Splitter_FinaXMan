package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Group
import com.example.finaxman.data.remote.GroupRemoteDataSource

class GroupRepository(private val remote: GroupRemoteDataSource) {

    suspend fun insertGroup(group: Group): SupabaseResult<Group> {
        return try {
            val result = remote.insertGroup(group)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to create group")
        }
    }

    suspend fun deleteGroup(group: Group): SupabaseResult<Unit> {
        return try {
            remote.deleteGroup(group)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to delete group")
        }
    }

    suspend fun getGroupById(groupId: Int): SupabaseResult<Group?> {
        return try {
            val result = remote.getGroupById(groupId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch group")
        }
    }


    suspend fun getGroupsForUser(userId: Int): SupabaseResult<List<Group>> {
        return try {
            val result = remote.getGroupsForUser(userId)
            SupabaseResult.Success(result)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch user's groups")
        }
    }
}