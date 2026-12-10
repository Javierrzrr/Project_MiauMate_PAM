package com.example.miaumate.core.supabase

import com.example.miaumate.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

/**
 * Singleton [SupabaseClient] untuk seluruh aplikasi.
 *
 * URL dan publishable key dibaca dari [BuildConfig], yang diisi dari `local.properties`.
 * Hanya publishable (anon) key yang boleh dipakai di aplikasi; JANGAN pernah memakai service_role key.
 *
 * Client hanya dipakai oleh repository di `data/repository`, tidak langsung oleh UI/ViewModel.
 */
object SupabaseProvider {

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            defaultSerializer = KotlinXSerializer(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                }
            )
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }
}
