package com.example.miaumate.feature.pets

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Baris tabel `pets` di Supabase. */
@Serializable
data class Pet(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val species: String,
    val breed: String,
    /** Umur dalam bulan. */
    val age: Int,
    val gender: String,
    val description: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String? = null,
    val status: String = PetStatus.AVAILABLE,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isAvailable: Boolean get() = status.equals(PetStatus.AVAILABLE, ignoreCase = true)
}

/** Data yang dikirim saat insert; id dan created_at diisi otomatis oleh database. */
@Serializable
data class NewPet(
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val species: String,
    val breed: String,
    val age: Int,
    val gender: String,
    val description: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String,
    val status: String = PetStatus.AVAILABLE
)

/** Data yang dikirim saat edit; owner_id, id, dan created_at tidak pernah diubah. */
@Serializable
data class PetUpdate(
    val name: String,
    val species: String,
    val breed: String,
    val age: Int,
    val gender: String,
    val description: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String?,
    val status: String
)

/** Payload update status saja (dipakai admin saat menyetujui adopsi). */
@Serializable
data class PetStatusUpdate(val status: String)

object PetSpecies {
    const val CAT = "Kucing"
    const val DOG = "Anjing"
    const val OTHER = "Lainnya"
    val all = listOf(CAT, DOG, OTHER)
}

object PetGender {
    const val MALE = "Jantan"
    const val FEMALE = "Betina"
    val all = listOf(MALE, FEMALE)
}

object PetStatus {
    const val AVAILABLE = "Tersedia"
    const val IN_PROCESS = "Dalam Proses"
    const val ADOPTED = "Diadopsi"
    val all = listOf(AVAILABLE, IN_PROCESS, ADOPTED)
}
