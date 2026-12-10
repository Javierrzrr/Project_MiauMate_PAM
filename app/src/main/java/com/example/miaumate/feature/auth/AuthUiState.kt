package com.example.miaumate.feature.auth

import com.example.miaumate.feature.profile.UserProfile

/** Status session Supabase (login/logout). */
sealed interface SessionState {
    /** Session sedang dimuat dari penyimpanan perangkat. */
    data object Loading : SessionState
    data class Authenticated(val user: AuthUser) : SessionState
    data object Unauthenticated : SessionState
}

/**
 * Status akses aplikasi = session + role dari tabel `profiles`.
 * Dipakai AppNavGraph untuk memilih Login, Admin Dashboard, atau Member Dashboard.
 */
sealed interface AccessState {
    /** Memuat session atau role. */
    data object Loading : AccessState
    data object Unauthenticated : AccessState
    data class Granted(val user: AuthUser, val profile: UserProfile) : AccessState {
        val isAdmin: Boolean get() = profile.isAdmin
    }
    /** Login berhasil tetapi role tidak bisa dibaca. */
    data class ProfileError(val user: AuthUser, val message: String) : AccessState
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class RegisterUiState(
    val fullName: String = "",
    val fullNameError: String? = null,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** Terisi email tujuan bila pendaftaran berhasil dan perlu konfirmasi email. */
    val confirmationSentTo: String? = null
)
