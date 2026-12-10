package com.example.miaumate.feature.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Data user yang login, dipakai di UI (tanpa tipe dari library Supabase). */
data class AuthUser(
    val id: String,
    val email: String,
    val createdAt: String?,
    val lastSignInAt: String?,
    val isEmailConfirmed: Boolean
)

enum class SignUpResult {
    /** Konfirmasi email nonaktif: user langsung login. */
    SignedIn,

    /** Konfirmasi email aktif: user harus membuka tautan di email sebelum bisa login. */
    NeedsEmailConfirmation
}

interface AuthRepository {
    /** Status session yang diperbarui otomatis (login, logout, token refresh, session dimuat dari penyimpanan). */
    val sessionState: Flow<SessionState>

    fun currentUser(): AuthUser?

    suspend fun signIn(email: String, password: String): Result<Unit>

    /**
     * Daftar akun. [fullName] dikirim sebagai metadata dan disalin trigger database ke
     * `profiles.full_name`. Role TIDAK dikirim: database selalu memberi role member.
     */
    suspend fun signUp(fullName: String, email: String, password: String): Result<SignUpResult>

    suspend fun signOut(): Result<Unit>
}

class AuthRepositoryImpl(private val supabase: SupabaseClient) : AuthRepository {

    private val auth get() = supabase.auth

    override val sessionState: Flow<SessionState> = supabase.auth.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Initializing -> SessionState.Loading
                is SessionStatus.Authenticated ->
                    (status.session.user ?: auth.currentUserOrNull())?.toAuthUser()
                        ?.let { SessionState.Authenticated(it) }
                        ?: SessionState.Unauthenticated
                is SessionStatus.NotAuthenticated -> SessionState.Unauthenticated
                // Gagal refresh token (mis. offline): session lama tetap tersimpan, user tetap dianggap login.
                is SessionStatus.RefreshFailure ->
                    auth.currentUserOrNull()?.toAuthUser()
                        ?.let { SessionState.Authenticated(it) }
                        ?: SessionState.Unauthenticated
            }
        }
        .distinctUntilChanged { old, new -> old.isSameSessionAs(new) }

    override fun currentUser(): AuthUser? = auth.currentUserOrNull()?.toAuthUser()

    override suspend fun signIn(email: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        }
    }

    override suspend fun signUp(fullName: String, email: String, password: String): Result<SignUpResult> = withContext(Dispatchers.IO) {
        runCatching {
            val user = auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                this.data = buildJsonObject { put("full_name", fullName.trim()) }
            }
            when {
                auth.currentSessionOrNull() != null -> SignUpResult.SignedIn
                // Supabase tidak membocorkan email yang sudah terdaftar: ia mengembalikan user tanpa identitas.
                user != null && user.identities?.isEmpty() == true ->
                    throw IllegalStateException("User already registered")
                else -> SignUpResult.NeedsEmailConfirmation
            }
        }
    }

    override suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            try {
                auth.signOut()
            } catch (e: Exception) {
                // Bila server tidak terjangkau, tetap hapus session lokal agar user benar-benar keluar.
                auth.clearSession()
            }
        }
    }

    private fun UserInfo.toAuthUser() = AuthUser(
        id = id,
        email = email.orEmpty(),
        createdAt = createdAt?.toString(),
        lastSignInAt = lastSignInAt?.toString(),
        isEmailConfirmed = emailConfirmedAt != null
    )

    private fun SessionState.isSameSessionAs(other: SessionState): Boolean = when {
        this is SessionState.Authenticated && other is SessionState.Authenticated -> user.id == other.user.id
        else -> this == other
    }
}
