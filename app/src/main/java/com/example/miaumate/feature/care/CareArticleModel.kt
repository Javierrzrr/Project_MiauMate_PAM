package com.example.miaumate.feature.care

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Baris tabel `care_articles` di Supabase. */
@Serializable
data class CareArticle(
    val id: String,
    @SerialName("author_id") val authorId: String,
    val title: String,
    val content: String,
    val category: String,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    /** Ringkasan dari isi artikel (tabel tidak punya kolom ringkasan). */
    val summary: String
        get() {
            val flat = content.replace(Regex("\\s+"), " ").trim()
            if (flat.length <= SUMMARY_LENGTH) return flat
            return flat.take(SUMMARY_LENGTH).substringBeforeLast(' ').trimEnd(',', '.', ';', ':') + "…"
        }

    private companion object {
        const val SUMMARY_LENGTH = 140
    }
}

/** Data yang dikirim saat insert; id dan created_at diisi otomatis oleh database. */
@Serializable
data class NewCareArticle(
    @SerialName("author_id") val authorId: String,
    val title: String,
    val content: String,
    val category: String,
    @SerialName("image_url") val imageUrl: String? = null
)

/** Data yang dikirim saat edit; author_id tidak pernah diubah. */
@Serializable
data class CareArticleUpdate(
    val title: String,
    val content: String,
    val category: String,
    @SerialName("image_url") val imageUrl: String?
)

object CareCategory {
    const val NUTRITION = "Nutrisi"
    const val HEALTH = "Kesehatan"
    const val GROOMING = "Perawatan"
    const val BEHAVIOR = "Perilaku"
    const val OTHER = "Lainnya"
    val all = listOf(NUTRITION, HEALTH, GROOMING, BEHAVIOR, OTHER)
}
