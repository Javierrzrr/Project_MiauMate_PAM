package com.example.miaumate.feature.pets

import android.net.Uri
import com.example.miaumate.core.components.UiState

/** State layar daftar hewan. */
data class PetsListUiState(
    val pets: UiState<List<Pet>> = UiState.Loading,
    /** null = semua jenis. */
    val selectedSpecies: String? = null,
    val isRefreshing: Boolean = false
)

/** State layar detail hewan. */
data class PetDetailUiState(
    val pet: UiState<Pet> = UiState.Loading,
    val currentUserId: String? = null,
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
    /** true setelah hewan berhasil dihapus; layar menutup diri. */
    val isDeleted: Boolean = false
) {
    val isOwnPet: Boolean
        get() = (pet as? UiState.Success)?.data?.ownerId == currentUserId
}

/** State form tambah / edit hewan. */
data class AddPetUiState(
    /** Terisi saat mode edit. */
    val editingPetId: String? = null,
    /** Memuat data hewan yang akan diedit. */
    val isLoadingPet: Boolean = false,
    val loadError: String? = null,
    /** URL foto lama saat mode edit (dipakai bila user tidak memilih foto baru). */
    val existingImageUrl: String? = null,
    val name: String = "",
    val species: String = PetSpecies.CAT,
    val breed: String = "",
    val age: String = "",
    val gender: String = PetGender.MALE,
    val description: String = "",
    val location: String = "",
    val status: String = PetStatus.AVAILABLE,
    val photoUri: Uri? = null,
    val nameError: String? = null,
    val breedError: String? = null,
    val ageError: String? = null,
    val descriptionError: String? = null,
    val locationError: String? = null,
    val photoError: String? = null,
    val isSubmitting: Boolean = false,
    /** Pesan progres saat menyimpan, mis. "Mengunggah foto...". */
    val progressMessage: String? = null,
    val errorMessage: String? = null,
    /** Id hewan yang berhasil disimpan; layar menutup diri saat terisi. */
    val savedPetId: String? = null
) {
    val isEditMode: Boolean get() = editingPetId != null
}
