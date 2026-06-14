// GroupMemberRemoteDataSource.kt
package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.GroupMember
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GroupMemberRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertMember(member: GroupMember) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.GROUP_MEMBERS)
            .insert(member)
    }

    suspend fun removeMember(groupId: Int, userId: Int) = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.GROUP_MEMBERS)
            .delete {
                filter {
                    eq("group_id", groupId)
                    eq("user_id", userId)
                }
            }
    }

    suspend fun getMembersForGroup(groupId: Int): List<GroupMember> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.GROUP_MEMBERS)
            .select {
                filter { eq("group_id", groupId) }
            }
            .decodeList<GroupMember>()
    }

    suspend fun getGroupsForMember(userId: Int): List<GroupMember> = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.GROUP_MEMBERS)
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeList<GroupMember>()
    }

    suspend fun isMemberExists(groupId: Int, userId: Int): Boolean =
        client
            .from(SupabaseTables.GROUP_MEMBERS)
            .select {
                filter {
                    eq("group_id", groupId)
                    eq("user_id", userId)
                }
                limit(1)
            }
            .decodeList<GroupMember>()
            .isNotEmpty()
}