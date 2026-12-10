package com.example.miaumate.feature.admin

import com.example.miaumate.core.components.UiState
import com.example.miaumate.feature.adoption.AdminAdoptionRequest
import com.example.miaumate.feature.profile.UserProfile

/** Ringkasan angka di Admin Dashboard. */
data class AdminStats(
    val pets: Long,
    val pendingRequests: Long,
    val articles: Long,
    val users: Long
)

data class AdminDashboardUiState(
    val adminName: String = "",
    val stats: UiState<AdminStats> = UiState.Loading
)

/** State layar Kelola Pengajuan Adopsi. */
data class AdminRequestsUiState(
    val requests: UiState<List<AdminAdoptionRequest>> = UiState.Loading,
    /** null = semua status. */
    val selectedStatus: String? = null,
    val isRefreshing: Boolean = false,
    /** Id pengajuan yang sedang diproses (tombol dinonaktifkan). */
    val processingId: String? = null,
    /** Pesan hasil aksi (sukses/gagal) untuk snackbar. */
    val message: String? = null
)

/** State layar Kelola Pengguna. */
data class AdminUsersUiState(
    val users: UiState<List<UserProfile>> = UiState.Loading,
    val isRefreshing: Boolean = false,
    /** Pengguna yang sedang diedit namanya (dialog terbuka). */
    val editingUser: UserProfile? = null,
    val editName: String = "",
    val editNameError: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null
)
