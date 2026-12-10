package com.example.miaumate.feature.care

import com.example.miaumate.core.supabase.SupabaseTables
import com.example.miaumate.core.util.AccessDeniedException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface CareArticlesRepository {
    /** Artikel terbaru lebih dulu. [category] null = semua kategori, [limit] null = tanpa batas. */
    suspend fun getArticles(category: String? = null, limit: Int? = null): Result<List<CareArticle>>

    suspend fun getArticleById(id: String): Result<CareArticle>

    /** Tambah artikel. RLS: hanya admin. */
    suspend fun addArticle(article: NewCareArticle): Result<CareArticle>

    /** Edit artikel. RLS: hanya admin. */
    suspend fun updateArticle(id: String, update: CareArticleUpdate): Result<CareArticle>

    /** Hapus artikel. RLS: hanya admin. */
    suspend fun deleteArticle(id: String): Result<CareArticle>

    /** Jumlah artikel (untuk ringkasan dashboard admin). */
    suspend fun countArticles(): Result<Long>
}

class CareArticlesRepositoryImpl(private val supabase: SupabaseClient) : CareArticlesRepository {

    private val table get() = supabase.from(SupabaseTables.CARE_ARTICLES)

    override suspend fun getArticles(category: String?, limit: Int?): Result<List<CareArticle>> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.select {
                    if (category != null) filter { eq("category", category) }
                    order("created_at", Order.DESCENDING)
                    if (limit != null) limit(limit.toLong())
                }.decodeList<CareArticle>()
            }
        }

    override suspend fun getArticleById(id: String): Result<CareArticle> = withContext(Dispatchers.IO) {
        runCatching {
            table.select { filter { eq("id", id) } }.decodeSingle<CareArticle>()
        }
    }

    override suspend fun addArticle(article: NewCareArticle): Result<CareArticle> = withContext(Dispatchers.IO) {
        runCatching {
            table.insert(article) { select() }.decodeSingle<CareArticle>()
        }
    }

    override suspend fun updateArticle(id: String, update: CareArticleUpdate): Result<CareArticle> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.update(update) {
                    filter { eq("id", id) }
                    select()
                }.decodeList<CareArticle>().firstOrNull() ?: throw AccessDeniedException()
            }
        }

    override suspend fun countArticles(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            table.select(Columns.list("id")) {
                head = true
                count(Count.EXACT)
            }.countOrNull() ?: 0L
        }
    }

    override suspend fun deleteArticle(id: String): Result<CareArticle> = withContext(Dispatchers.IO) {
        runCatching {
            table.delete {
                filter { eq("id", id) }
                select()
            }.decodeList<CareArticle>().firstOrNull() ?: throw AccessDeniedException()
        }
    }
}
