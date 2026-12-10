package com.example.miaumate.core.supabase

/** Nama tabel di Supabase PostgreSQL. */
object SupabaseTables {
    const val PROFILES = "profiles"
    const val PETS = "pets"
    const val ADOPTION_REQUESTS = "adoption_requests"
    const val CARE_ARTICLES = "care_articles"
}

/** Nama bucket di Supabase Storage (dibuat oleh supabase/schema.sql). */
object SupabaseBuckets {
    const val PET_PHOTOS = "pet-photos"
    const val CARE_IMAGES = "care-images"
}
