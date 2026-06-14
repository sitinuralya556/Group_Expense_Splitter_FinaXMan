package com.example.finaxman.api.supabase

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseClient {

    val client = createSupabaseClient(
        supabaseUrl = "https://toqifwmqkwcuiaxphhok.supabase.co",
        supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InRvcWlmd21xa3djdWlheHBoaG9rIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjkwODcwMDAsImV4cCI6MjA4NDY2MzAwMH0.GZ5uF5G9BaF4-BpfbC0oiMzHpYfCU7s0jeZn-wX_Qs0"
    ) {
        install(Postgrest)
        install(Storage)
    }
}