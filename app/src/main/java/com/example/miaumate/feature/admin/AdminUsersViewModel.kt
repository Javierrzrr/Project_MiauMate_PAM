package com.example.miaumate.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.util.Validators
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.profile.ProfileRepository
import com.example.miaumate.feature.profile.UserProfile
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Kelola Pengguna (admin): daftar semua profile beserta role, dan ubah nama lengkap.
 * Role tidak bisa diubah dari aplikasi (dikunci oleh database); admin diberikan lewat SQL Editor.
 */
class AdminUsersViewModel(private val profileRepository: ProfileRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsersUiState())
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    init { loadUsers() }

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update {
                val keep = it.users is UiState.Success
                it.copy(users = if (keep) it.users else UiState.Loading, isRefreshing = keep)
            }
            val result = profileRepository.getAllProfiles()
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    users = result.fold(
                        onSuccess = { list -> if (list.isEmpty()) UiState.Empty else UiState.Success(list) },
                        onFailure = { e -> UiState.Error(e.toUserMessage()) }
                    )
                )
            }
        }
    }

    fun startEdit(user: UserProfile) = _uiState.update {
        it.copy(editingUser = user, editName = user.fullName.orEmpty(), editNameError = null)
    }

    fun onEditNameChange(value: String) = _uiState.update { it.copy(editName = value, editNameError = null) }

    fun cancelEdit() = _uiState.update { if (it.isSaving) it else it.copy(editingUser = null) }

    fun saveName() {
        val state = _uiState.value
        val user = state.editingUser ?: return
        if (state.isSaving) return
        val error = Validators.required(state.editName, "Nama lengkap", minLength = 2, maxLength = 60)
        if (error != null) {
            _uiState.update { it.copy(editNameError = error) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            profileRepository.updateFullName(user.id, state.editName)
                .onSuccess { updated ->
                    _uiState.update { s ->
                        val list = (s.users as? UiState.Success)?.data?.map { if (it.id == updated.id) updated else it }
                        s.copy(
                            isSaving = false,
                            editingUser = null,
                            users = list?.let { UiState.Success(it) } ?: s.users,
                            message = "Nama pengguna diperbarui."
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, editNameError = e.toUserMessage()) } }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AdminUsersViewModel(miauMateApp().container.profileRepository) }
        }
    }
}
