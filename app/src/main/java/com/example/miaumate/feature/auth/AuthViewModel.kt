package com.example.miaumate.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.util.Validators
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.profile.ProfileRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel autentikasi. Di-scope ke Activity sehingga satu instance dipakai oleh
 * AppNavGraph (status akses + role) dan layar Login/Register (form).
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    /** Dinaikkan untuk membaca ulang role (tombol "Coba lagi"). */
    private val profileReloadTrigger = MutableStateFlow(0)

    /**
     * Setelah login, role dibaca dari tabel `profiles` (bukan dari user_metadata).
     * Setiap login/logout/coba lagi memicu pembacaan ulang.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val accessState: StateFlow<AccessState> =
        combine(authRepository.sessionState, profileReloadTrigger) { session, _ -> session }
            .flatMapLatest { session ->
                when (session) {
                    SessionState.Loading -> flowOf(AccessState.Loading)
                    SessionState.Unauthenticated -> flowOf(AccessState.Unauthenticated)
                    is SessionState.Authenticated -> flow {
                        emit(AccessState.Loading)
                        emit(
                            profileRepository.getProfile(session.user.id).fold(
                                onSuccess = { profile -> AccessState.Granted(session.user, profile) },
                                onFailure = { e -> AccessState.ProfileError(session.user, e.toUserMessage()) }
                            )
                        )
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AccessState.Loading)

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    fun retryLoadProfile() = profileReloadTrigger.update { it + 1 }

    /** Keluar dari layar error profile. */
    fun logout() {
        viewModelScope.launch { authRepository.signOut() }
    }

    // ---------- Login ----------

    fun onLoginEmailChange(value: String) =
        _loginState.update { it.copy(email = value, emailError = null, errorMessage = null) }

    fun onLoginPasswordChange(value: String) =
        _loginState.update { it.copy(password = value, passwordError = null, errorMessage = null) }

    fun login() {
        val state = _loginState.value
        if (state.isLoading) return
        val emailError = Validators.email(state.email)
        val passwordError = if (state.password.isEmpty()) "Password wajib diisi" else null
        if (emailError != null || passwordError != null) {
            _loginState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.signIn(state.email, state.password)
                .onSuccess {
                    // Navigasi ke dashboard sesuai role dilakukan AppNavGraph saat accessState berubah.
                    _loginState.value = LoginUiState()
                }
                .onFailure { e ->
                    _loginState.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) }
                }
        }
    }

    // ---------- Register ----------

    fun onRegisterFullNameChange(value: String) =
        _registerState.update { it.copy(fullName = value, fullNameError = null, errorMessage = null) }

    fun onRegisterEmailChange(value: String) =
        _registerState.update { it.copy(email = value, emailError = null, errorMessage = null) }

    fun onRegisterPasswordChange(value: String) =
        _registerState.update { it.copy(password = value, passwordError = null, errorMessage = null) }

    fun onRegisterConfirmPasswordChange(value: String) =
        _registerState.update { it.copy(confirmPassword = value, confirmPasswordError = null, errorMessage = null) }

    fun register() {
        val state = _registerState.value
        if (state.isLoading) return
        val fullNameError = Validators.required(state.fullName, "Nama lengkap", minLength = 2, maxLength = 60)
        val emailError = Validators.email(state.email)
        val passwordError = Validators.password(state.password)
        val confirmError = Validators.confirmPassword(state.password, state.confirmPassword)
        if (listOf(fullNameError, emailError, passwordError, confirmError).any { it != null }) {
            _registerState.update {
                it.copy(
                    fullNameError = fullNameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError
                )
            }
            return
        }
        viewModelScope.launch {
            _registerState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.signUp(state.fullName, state.email, state.password)
                .onSuccess { result ->
                    when (result) {
                        SignUpResult.SignedIn -> _registerState.value = RegisterUiState()
                        SignUpResult.NeedsEmailConfirmation ->
                            _registerState.value = RegisterUiState(confirmationSentTo = state.email.trim())
                    }
                }
                .onFailure { e ->
                    _registerState.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) }
                }
        }
    }

    /** Dipanggil saat user kembali ke Login setelah mendaftar; email diisikan ke form login. */
    fun finishRegistration() {
        val email = _registerState.value.confirmationSentTo
        _registerState.value = RegisterUiState()
        if (email != null) _loginState.update { LoginUiState(email = email) }
    }

    fun clearRegisterForm() {
        _registerState.value = RegisterUiState()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                AuthViewModel(container.authRepository, container.profileRepository)
            }
        }
    }
}
