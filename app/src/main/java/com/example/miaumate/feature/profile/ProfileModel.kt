package com.example.miaumate.feature.profile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Baris tabel `profiles` di Supabase.
 * [role] adalah satu-satunya sumber role di aplikasi (bukan user_metadata).
 */
@Serializable
data class UserProfile(
    val id: String,
    @SerialName("full_name") val fullName: String? = null,
    val role: String = UserRole.MEMBER,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

/** Payload update: aplikasi hanya boleh mengubah full_name (role dikunci oleh database). */
@Serializable
data class ProfileNameUpdate(@SerialName("full_name") val fullName: String)

object UserRole {
    const val ADMIN = "admin"
    const val MEMBER = "member"

    fun label(role: String): String = when (role) {
        ADMIN -> "Admin"
        else -> "Member"
    }
}
