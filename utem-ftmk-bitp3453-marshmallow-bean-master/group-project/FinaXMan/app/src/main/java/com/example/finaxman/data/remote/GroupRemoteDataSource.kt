package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.Group
import com.example.finaxman.data.entity.GroupMember
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GroupRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun insertGroup(group: Group): Group = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.GROUPS)
            .insert(group) { select() }
            .decodeSingle()
    }

    suspend fun updateGroup(group: Group) = withContext(Dispatchers.IO) {
        requireNotNull(group.group_id)

        client.from(SupabaseTables.GROUPS)
            .update({
                set("name", group.name)
                set("description", group.description)
                set("is_active", group.is_active)
            }) {
                filter { eq("group_id", group.group_id) }
            }
    }

    suspend fun deleteGroup(group: Group) = withContext(Dispatchers.IO) {
        requireNotNull(group.group_id)

        client.from(SupabaseTables.GROUPS)
            .delete { filter { eq("group_id", group.group_id) } }
    }

    suspend fun getGroupById(groupId: Int): Group? =
        client.from(SupabaseTables.GROUPS)
            .select { filter { eq("group_id", groupId) } }
            .decodeSingleOrNull()

    suspend fun getGroupsCreatedByUser(userId: Int): List<Group> =
        client.from(SupabaseTables.GROUPS)
            .select { filter { eq("creator_user_id", userId) } }
            .decodeList()

    suspend fun getGroupsForUser(userId: Int): List<Group> {
        val memberships = client.from(SupabaseTables.GROUP_MEMBERS)
            .select { filter { eq("user_id", userId) } }
            .decodeList<GroupMember>()

        return memberships.mapNotNull {
            client.from(SupabaseTables.GROUPS)
                .select { filter { eq("group_id", it.group_id) } }
                .decodeSingleOrNull()
        }
    }

    suspend fun getGroupsWithDetails(userId: Int): List<Group> {
        val memberships = client.from(SupabaseTables.GROUP_MEMBERS)
            .select(columns = Columns.list("group_id")) {
                filter { eq("user_id", userId) }
            }
            .decodeList<GroupMember>()

        val groupIds = memberships.map { it.group_id }

        if (groupIds.isEmpty()) return emptyList()

        return client.from(SupabaseTables.GROUPS)
            .select(
                columns = Columns.list(
                    "*",
                    "expenses(*, expense_splits(*))",
                    "settlements(*)"
                )
            ) {
                filter { isIn("group_id", groupIds) }
            }
            .decodeList<Group>()
    }
}
