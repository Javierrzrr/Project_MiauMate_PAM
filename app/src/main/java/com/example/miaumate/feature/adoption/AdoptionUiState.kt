package com.example.miaumate.feature.adoption

import com.example.miaumate.core.components.UiState
import com.example.miaumate.feature.pets.Pet

/** State form pengajuan adopsi. */
data class AdoptionFormUiState(
    val pet: UiState<Pet> = UiState.Loading,
    /** true bila user sudah pernah mengajukan untuk hewan ini. */
    val alreadyRequested: Boolean = false,
    val isOwnPet: Boolean = false,
    val reason: String = "",
    val contact: String = "",
    val reasonError: String? = null,
    val contactError: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    /** true setelah pengajuan berhasil tersimpan. */
    val isSubmitted: Boolean = false
)

/** State layar riwayat pengajuan (My Requests). */
data class MyRequestsUiState(
    val requests: UiState<List<MyAdoptionRequest>> = UiState.Loading,
    val isRefreshing: Boolean = false
)
