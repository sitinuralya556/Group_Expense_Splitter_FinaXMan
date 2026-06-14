package com.example.finaxman.data.remote

import android.content.Context
import android.net.Uri
import com.example.finaxman.api.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StorageRemoteDataSource {

    private val client = SupabaseClient.client
    private val storageBucket = "receipts"

    suspend fun uploadReceipt(context: Context, uri: Uri): Pair<String, String> = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "receipt_${timestamp}.jpg"

        val inputStream = context.contentResolver.openInputStream(uri)
        checkNotNull(inputStream) { "Cannot open input stream for URI: $uri" }

        client.storage
            .from(storageBucket)
            .upload(
                path = fileName,
                data = inputStream.readBytes()
            )

        // Return path and public URL
        Pair(fileName, client.storage.from(storageBucket).publicUrl(fileName))
    }

    suspend fun uploadAvatar(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val random = (1000..9999).random()
        val fileName = "avatar_${timestamp}_${random}.jpg"

        val inputStream = context.contentResolver.openInputStream(uri)
        checkNotNull(inputStream) { "Cannot open input stream for URI: $uri" }

        client.storage
            .from(storageBucket)
            .upload(
                path = fileName,
                data = inputStream.readBytes()
            )

        // Return public URL
        client.storage.from(storageBucket).publicUrl(fileName)
    }
}