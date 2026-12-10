package com.example.miaumate.feature.profile

import com.example.miaumate.feature.auth.AuthUser

data class ProfileUiState(
    val user: AuthUser? = null,
    /** Baris `profiles` milik user (nama lengkap + role); null saat belum termuat. */
    val profile: UserProfile? = null,
    val displayName: String = "",
    val appVersion: String = "",
    val isLoggingOut: Boolean = false,
    val errorMessage: String? = null
) {
    val roleLabel: String? get() = profile?.let { UserRole.label(it.role) }
}
