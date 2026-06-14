// UserRemoteDataSource.kt
package com.example.finaxman.data.remote

import com.example.finaxman.api.supabase.SupabaseClient
import com.example.finaxman.api.supabase.SupabaseTables
import com.example.finaxman.data.entity.RegisterRequest
import com.example.finaxman.data.entity.User
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UserRemoteDataSource {

    private val client = SupabaseClient.client

    suspend fun login(email: String, password: String): User? {
        // INSECURE: Querying table manually as requested
        return client
            .from(SupabaseTables.USERS)
            .select {
                filter {
                    eq("email", email)
                    eq("password", password)
                }
                limit(1)
            }
            .decodeSingleOrNull<User>()
    }

    suspend fun register(request: RegisterRequest): User {
        // INSECURE: Storing password directly in table as requested
        return client
            .from(SupabaseTables.USERS)
            .insert(request) {
                select(
                    Columns.list(
                        "user_id",
                        "email",
                        "name",
                        "avatar_url",
                        "notification_enabled",
                        "created_at"
                    )
                )
            }
            .decodeSingle<User>()
    }

    suspend fun checkEmailExists(email: String): Boolean {
        return client
            .from(SupabaseTables.USERS)
            .select {
                filter { eq("email", email) }
                limit(1)
            }
            .decodeSingleOrNull<User>() != null
    }

    suspend fun getUserById(userId: Int): User? = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.USERS)
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeSingleOrNull<User>()
    }

    suspend fun getUserByEmail(email: String): User? = withContext(Dispatchers.IO) {
        client
            .from(SupabaseTables.USERS)
            .select {
                filter { eq("email", email) }
            }
            .decodeSingleOrNull<User>()
    }

    suspend fun updateUser(user: User): User? = withContext(Dispatchers.IO) {
        try {
            client
                .from(SupabaseTables.USERS)
                .update({
                    set("name", user.name ?: "")
                    set("avatar_url", user.avatar_url)
                    set("notification_enabled", user.notification_enabled)
                }) {
                    filter { eq("user_id", user.user_id) }
                    select()
                }
                .decodeSingleOrNull<User>()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // Always return latest user state
        getUserById(user.user_id)
    }

    suspend fun updatePassword(userId: Int, newPassword: String): User? = withContext(Dispatchers.IO) {
        // 1. Try to Update
        try {
            client
                .from(SupabaseTables.USERS)
                .update({
                    set("password", newPassword)
                }) {
                    filter { eq("user_id", userId) }
                    select() // Request return, but it might still fail with EOF if 204
                }
                .decodeSingleOrNull<User>()
        } catch (e: Exception) {
            // Ignore JSON/EOF errors (Supabase might return 204 No Content)
            e.printStackTrace()
        }

        // 2. Always fetch clean data to verify
        getUserById(userId)
    }
}