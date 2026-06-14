package com.example.finaxman.data.repository

import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.GroupMember
import com.example.finaxman.data.remote.GroupMemberRemoteDataSource

class GroupMemberRepository(
    private val remote: GroupMemberRemoteDataSource
) {

    suspend fun insertMember(member: GroupMember): SupabaseResult<Unit> =
        try {
            remote.insertMember(member)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to add member")
        }

    suspend fun removeMember(groupId: Int, userId: Int): SupabaseResult<Unit> =
        try {
            remote.removeMember(groupId, userId)
            SupabaseResult.Success(Unit)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to remove member")
        }

    suspend fun getMembersForGroup(groupId: Int): SupabaseResult<List<GroupMember>> =
        try {
            SupabaseResult.Success(remote.getMembersForGroup(groupId))
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch members")
        }

    suspend fun isMemberExists(groupId: Int, userId: Int): SupabaseResult<Boolean> =
        try {
            SupabaseResult.Success(remote.isMemberExists(groupId, userId))
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to check membership")
        }
}
