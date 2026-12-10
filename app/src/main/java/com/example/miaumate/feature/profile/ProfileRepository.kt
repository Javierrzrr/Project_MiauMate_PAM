package com.example.miaumate.feature.profile

import com.example.miaumate.core.supabase.SupabaseTables
import com.example.miaumate.core.util.AccessDeniedException
import com.example.miaumate.core.util.ProfileNotFoundException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ProfileRepository {
    /** Profile milik user [userId], termasuk role-nya. */
    suspend fun getProfile(userId: String): Result<UserProfile>

    /** Semua profile (RLS hanya mengizinkan admin melihat profile orang lain). */
    suspend fun getAllProfiles(): Result<List<UserProfile>>

    /** Profile untuk sekumpulan id (mis. nama pengaju adopsi). */
    suspend fun getProfilesByIds(ids: List<String>): Result<List<UserProfile>>

    /** Ubah nama lengkap. Kolom role tidak pernah dikirim. */
    suspend fun updateFullName(userId: String, fullName: String): Result<UserProfile>

    /** Jumlah pengguna yang terlihat (admin: semua). */
    suspend fun countProfiles(): Result<Long>
}

class ProfileRepositoryImpl(private val supabase: SupabaseClient) : ProfileRepository {

    private val table get() = supabase.from(SupabaseTables.PROFILES)

    override suspend fun getProfile(userId: String): Result<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            table.select { filter { eq("id", userId) } }
                .decodeSingleOrNull<UserProfile>()
                ?: throw ProfileNotFoundException()
        }
    }

    override suspend fun getAllProfiles(): Result<List<UserProfile>> = withContext(Dispatchers.IO) {
        runCatching {
            table.select { order("created_at", Order.DESCENDING) }.decodeList<UserProfile>()
        }
    }

    override suspend fun getProfilesByIds(ids: List<String>): Result<List<UserProfile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (ids.isEmpty()) emptyList()
                else table.select { filter { isIn("id", ids) } }.decodeList<UserProfile>()
            }
        }

    override suspend fun countProfiles(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            table.select(Columns.list("id")) {
                head = true
                count(Count.EXACT)
            }.countOrNull() ?: 0L
        }
    }

    override suspend fun updateFullName(userId: String, fullName: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.update(ProfileNameUpdate(fullName.trim())) {
                    filter { eq("id", userId) }
                    select()
                }.decodeList<UserProfile>().firstOrNull() ?: throw AccessDeniedException()
            }
        }
}
