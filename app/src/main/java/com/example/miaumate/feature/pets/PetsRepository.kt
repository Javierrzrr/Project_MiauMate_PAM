package com.example.miaumate.feature.pets

import com.example.miaumate.core.supabase.SupabaseTables
import com.example.miaumate.core.util.AccessDeniedException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface PetsRepository {
    /** Semua hewan, terbaru lebih dulu. [species] null = semua jenis. */
    suspend fun getPets(species: String? = null): Result<List<Pet>>

    /** Hewan berstatus Tersedia terbaru, untuk rekomendasi di Home. */
    suspend fun getRecommendedPets(limit: Int): Result<List<Pet>>

    suspend fun getPetById(id: String): Result<Pet>

    suspend fun getPetsByIds(ids: List<String>): Result<List<Pet>>

    suspend fun addPet(pet: NewPet): Result<Pet>

    /** Edit hewan. RLS: hanya pemilik atau admin; selain itu gagal dengan [AccessDeniedException]. */
    suspend fun updatePet(id: String, update: PetUpdate): Result<Pet>

    /** Ubah status saja (admin saat menyetujui adopsi). */
    suspend fun updateStatus(id: String, status: String): Result<Pet>

    /** Hapus hewan. RLS: hanya pemilik atau admin. */
    suspend fun deletePet(id: String): Result<Pet>

    /** Jumlah hewan (untuk ringkasan dashboard admin). */
    suspend fun countPets(): Result<Long>
}

class PetsRepositoryImpl(private val supabase: SupabaseClient) : PetsRepository {

    private val table get() = supabase.from(SupabaseTables.PETS)

    override suspend fun getPets(species: String?): Result<List<Pet>> = withContext(Dispatchers.IO) {
        runCatching {
            table.select {
                if (species != null) filter { eq("species", species) }
                order("created_at", Order.DESCENDING)
            }.decodeList<Pet>()
        }
    }

    override suspend fun getRecommendedPets(limit: Int): Result<List<Pet>> = withContext(Dispatchers.IO) {
        runCatching {
            table.select {
                filter { eq("status", PetStatus.AVAILABLE) }
                order("created_at", Order.DESCENDING)
                limit(limit.toLong())
            }.decodeList<Pet>()
        }
    }

    override suspend fun getPetById(id: String): Result<Pet> = withContext(Dispatchers.IO) {
        runCatching {
            table.select { filter { eq("id", id) } }.decodeSingle<Pet>()
        }
    }

    override suspend fun getPetsByIds(ids: List<String>): Result<List<Pet>> = withContext(Dispatchers.IO) {
        runCatching {
            if (ids.isEmpty()) emptyList()
            else table.select { filter { isIn("id", ids) } }.decodeList<Pet>()
        }
    }

    override suspend fun addPet(pet: NewPet): Result<Pet> = withContext(Dispatchers.IO) {
        runCatching {
            table.insert(pet) { select() }.decodeSingle<Pet>()
        }
    }

    // RLS tidak melempar error untuk update/delete yang ditolak — hasilnya 0 baris.
    // Karena itu baris hasil diminta kembali (select()) dan 0 baris dianggap akses ditolak.

    override suspend fun updatePet(id: String, update: PetUpdate): Result<Pet> = withContext(Dispatchers.IO) {
        runCatching {
            table.update(update) {
                filter { eq("id", id) }
                select()
            }.decodeList<Pet>().firstOrNull() ?: throw AccessDeniedException()
        }
    }

    override suspend fun updateStatus(id: String, status: String): Result<Pet> = withContext(Dispatchers.IO) {
        runCatching {
            table.update(PetStatusUpdate(status)) {
                filter { eq("id", id) }
                select()
            }.decodeList<Pet>().firstOrNull() ?: throw AccessDeniedException()
        }
    }

    override suspend fun countPets(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            table.select(Columns.list("id")) {
                head = true
                count(Count.EXACT)
            }.countOrNull() ?: 0L
        }
    }

    override suspend fun deletePet(id: String): Result<Pet> = withContext(Dispatchers.IO) {
        runCatching {
            table.delete {
                filter { eq("id", id) }
                select()
            }.decodeList<Pet>().firstOrNull() ?: throw AccessDeniedException()
        }
    }
}
