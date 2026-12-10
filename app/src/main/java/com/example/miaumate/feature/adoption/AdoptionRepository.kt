package com.example.miaumate.feature.adoption

import com.example.miaumate.core.supabase.SupabaseTables
import com.example.miaumate.core.util.AccessDeniedException
import com.example.miaumate.core.util.DuplicateRequestException
import com.example.miaumate.core.util.isUniqueViolation
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

interface AdoptionRepository {
    /** Riwayat pengajuan milik [applicantId], terbaru lebih dulu. */
    suspend fun getMyRequests(applicantId: String): Result<List<AdoptionRequest>>

    /** true bila [applicantId] sudah pernah mengajukan adopsi untuk [petId]. */
    suspend fun hasRequested(petId: String, applicantId: String): Result<Boolean>

    /** Kirim pengajuan. Gagal dengan [DuplicateRequestException] bila sudah pernah mengajukan. */
    suspend fun createRequest(request: NewAdoptionRequest): Result<AdoptionRequest>

    /** Semua pengajuan (RLS: hanya admin yang melihat pengajuan orang lain). [status] null = semua. */
    suspend fun getAllRequests(status: String? = null): Result<List<AdoptionRequest>>

    /** Terima/tolak pengajuan. RLS: hanya admin. */
    suspend fun updateStatus(requestId: String, status: String): Result<AdoptionRequest>

    /** Tolak pengajuan lain yang masih Menunggu untuk hewan yang sama (setelah satu disetujui). */
    suspend fun rejectOtherPending(petId: String, exceptRequestId: String): Result<Int>

    /** Jumlah pengajuan yang terlihat oleh user (admin: semua). [status] null = semua status. */
    suspend fun countRequests(status: String? = null): Result<Long>
}

class AdoptionRepositoryImpl(private val supabase: SupabaseClient) : AdoptionRepository {

    private val table get() = supabase.from(SupabaseTables.ADOPTION_REQUESTS)

    @Serializable
    private data class IdOnly(val id: String)

    override suspend fun getMyRequests(applicantId: String): Result<List<AdoptionRequest>> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.select {
                    filter { eq("applicant_id", applicantId) }
                    order("created_at", Order.DESCENDING)
                }.decodeList<AdoptionRequest>()
            }
        }

    override suspend fun hasRequested(petId: String, applicantId: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.select(columns = io.github.jan.supabase.postgrest.query.Columns.list("id")) {
                    filter {
                        eq("pet_id", petId)
                        eq("applicant_id", applicantId)
                    }
                    limit(1)
                }.decodeList<IdOnly>().isNotEmpty()
            }
        }

    override suspend fun createRequest(request: NewAdoptionRequest): Result<AdoptionRequest> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Cek di aplikasi terlebih dahulu; unique index di database tetap menjadi pengaman akhir.
                if (hasRequested(request.petId, request.applicantId).getOrThrow()) {
                    throw DuplicateRequestException()
                }
                try {
                    table.insert(request) { select() }.decodeSingle<AdoptionRequest>()
                } catch (e: Exception) {
                    if (e.isUniqueViolation()) throw DuplicateRequestException() else throw e
                }
            }
        }

    @Serializable
    private data class StatusUpdate(val status: String)

    override suspend fun getAllRequests(status: String?): Result<List<AdoptionRequest>> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.select {
                    if (status != null) filter { eq("status", status) }
                    order("created_at", Order.DESCENDING)
                }.decodeList<AdoptionRequest>()
            }
        }

    override suspend fun updateStatus(requestId: String, status: String): Result<AdoptionRequest> =
        withContext(Dispatchers.IO) {
            runCatching {
                // 0 baris = ditolak RLS (bukan admin) atau pengajuan sudah dihapus.
                table.update(StatusUpdate(status)) {
                    filter { eq("id", requestId) }
                    select()
                }.decodeList<AdoptionRequest>().firstOrNull() ?: throw AccessDeniedException()
            }
        }

    override suspend fun countRequests(status: String?): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            table.select(Columns.list("id")) {
                head = true
                count(Count.EXACT)
                if (status != null) filter { eq("status", status) }
            }.countOrNull() ?: 0L
        }
    }

    override suspend fun rejectOtherPending(petId: String, exceptRequestId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                table.update(StatusUpdate(AdoptionStatus.REJECTED)) {
                    filter {
                        eq("pet_id", petId)
                        eq("status", AdoptionStatus.PENDING)
                        neq("id", exceptRequestId)
                    }
                    select()
                }.decodeList<AdoptionRequest>().size
            }
        }
}
