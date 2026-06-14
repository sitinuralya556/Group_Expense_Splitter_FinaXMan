package com.example.finaxman.data.repository

import android.content.Context
import android.net.Uri
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.RegisterRequest
import com.example.finaxman.data.entity.User
import com.example.finaxman.data.remote.StorageRemoteDataSource
import com.example.finaxman.data.remote.UserRemoteDataSource

class UserRepository(
    private val remote: UserRemoteDataSource,
    private val storage: StorageRemoteDataSource = StorageRemoteDataSource()
) {

    suspend fun login(email: String, password: String): SupabaseResult<User> {
        return try {
            val user = remote.login(email, password)
            user?.let { SupabaseResult.Success(it) }
                ?: SupabaseResult.Error("Invalid credentials")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Login failed")
        }
    }

    suspend fun register(
        email: String,
        password: String,
        name: String?,
        avatarUrl: String?
    ): SupabaseResult<User> {
        return try {
            if (remote.checkEmailExists(email)) {
                SupabaseResult.Error("Email already registered")
            } else {
                val user = remote.register(
                    RegisterRequest(
                        email = email,
                        name = name,
                        password = password,
                        avatar_url = avatarUrl
                    )
                )
                SupabaseResult.Success(user)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Registration failed")
        }
    }

    suspend fun getUserByEmail(email: String): SupabaseResult<User> {
        return try {
            val user = remote.getUserByEmail(email)
            user?.let { SupabaseResult.Success(it) }
                ?: SupabaseResult.Error("User not found")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Search failed")
        }
    }
    suspend fun uploadAvatar(context: Context, uri: Uri): SupabaseResult<String> {
        return try {
            val url = storage.uploadAvatar(context, uri)
            SupabaseResult.Success(url)
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to upload avatar")
        }
    }

    suspend fun updateUser(user: User): SupabaseResult<User> {
        return try {
            val updatedUser = remote.updateUser(user)
            updatedUser?.let { SupabaseResult.Success(it) }
                ?: SupabaseResult.Error("Failed to update user")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Update failed")
        }
    }

    suspend fun updatePassword(userId: Int, newPassword: String): SupabaseResult<User> {
        return try {
            val updatedUser = remote.updatePassword(userId, newPassword)
            updatedUser?.let { SupabaseResult.Success(it) }
                ?: SupabaseResult.Error("Failed to update password")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Password update failed")
        }
    }

    suspend fun getUserById(userId: Int): SupabaseResult<User> {
        return try {
            val user = remote.getUserById(userId)
            user?.let { SupabaseResult.Success(it) } ?: SupabaseResult.Error("User not found")
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "Failed to fetch user")
        }
    }
}
