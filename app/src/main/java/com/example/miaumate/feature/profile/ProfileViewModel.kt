package com.example.miaumate.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.BuildConfig
import com.example.miaumate.core.util.displayNameFromEmail
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.feature.auth.SessionState
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Profil akun: data session, nama lengkap & role dari tabel `profiles`, dan logout. */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState(appVersion = BuildConfig.VERSION_NAME))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        // Data akun selalu mengikuti session Supabase yang aktif.
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val user = (session as? SessionState.Authenticated)?.user
                _uiState.update { it.copy(user = user, displayName = displayNameFromEmail(user?.email)) }
                if (user != null) loadProfile(user.id)
            }
        }
    }

    private fun loadProfile(userId: String) {
        viewModelScope.launch {
            profileRepository.getProfile(userId).onSuccess { profile ->
                _uiState.update { state ->
                    state.copy(
                        profile = profile,
                        displayName = profile.fullName?.takeIf { it.isNotBlank() } ?: state.displayName
                    )
                }
            }
            // Gagal membaca profile tidak menghalangi layar; email tetap tampil.
        }
    }

    /**
     * Logout: mengakhiri session di Supabase dan menghapus session yang tersimpan di perangkat.
     * Perpindahan ke layar Login dilakukan AppNavGraph saat status session menjadi Unauthenticated.
     */
    fun logout() {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true, errorMessage = null) }
            authRepository.signOut()
                .onFailure { e -> _uiState.update { it.copy(isLoggingOut = false, errorMessage = e.toUserMessage()) } }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                ProfileViewModel(container.authRepository, container.profileRepository)
            }
        }
    }
}
