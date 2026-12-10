package com.example.miaumate.feature.adoption

import com.example.miaumate.feature.pets.Pet
import com.example.miaumate.feature.profile.UserProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Baris tabel `adoption_requests` di Supabase. */
@Serializable
data class AdoptionRequest(
    val id: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("applicant_id") val applicantId: String,
    val reason: String,
    val contact: String,
    val status: String = AdoptionStatus.PENDING,
    @SerialName("created_at") val createdAt: String? = null
)

/** Data yang dikirim saat insert; id dan created_at diisi otomatis oleh database. */
@Serializable
data class NewAdoptionRequest(
    @SerialName("pet_id") val petId: String,
    @SerialName("applicant_id") val applicantId: String,
    val reason: String,
    val contact: String,
    val status: String = AdoptionStatus.PENDING
)

/** Pengajuan beserta data hewannya, untuk layar riwayat. [pet] null bila hewan sudah dihapus. */
data class MyAdoptionRequest(
    val request: AdoptionRequest,
    val pet: Pet?
)

/** Pengajuan beserta hewan dan profil pengaju, untuk layar kelola pengajuan (admin). */
data class AdminAdoptionRequest(
    val request: AdoptionRequest,
    val pet: Pet?,
    val applicant: UserProfile?
)

object AdoptionStatus {
    const val PENDING = "Menunggu"
    const val APPROVED = "Disetujui"
    const val REJECTED = "Ditolak"
    val all = listOf(PENDING, APPROVED, REJECTED)
}
