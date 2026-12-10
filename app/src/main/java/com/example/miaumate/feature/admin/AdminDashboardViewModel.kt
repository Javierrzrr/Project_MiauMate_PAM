package com.example.miaumate.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.util.displayNameFromEmail
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.adoption.AdoptionRepository
import com.example.miaumate.feature.adoption.AdoptionStatus
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.feature.care.CareArticlesRepository
import com.example.miaumate.feature.pets.PetsRepository
import com.example.miaumate.feature.profile.ProfileRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Admin Dashboard: sapaan + ringkasan jumlah data dari database. */
class AdminDashboardViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val petsRepository: PetsRepository,
    private val adoptionRepository: AdoptionRepository,
    private val careArticlesRepository: CareArticlesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    init {
        loadName()
        loadStats()
    }

    private fun loadName() {
        viewModelScope.launch {
            val user = authRepository.currentUser() ?: return@launch
            _uiState.update { it.copy(adminName = displayNameFromEmail(user.email)) }
            profileRepository.getProfile(user.id).onSuccess { profile ->
                val name = profile.fullName?.takeIf { it.isNotBlank() } ?: return@onSuccess
                _uiState.update { it.copy(adminName = name) }
            }
        }
    }

    /** Dipanggil saat dashboard tampil kembali agar angka selalu terbaru. */
    fun loadStats() {
        viewModelScope.launch {
            if (_uiState.value.stats !is UiState.Success) _uiState.update { it.copy(stats = UiState.Loading) }
            val pets = async { petsRepository.countPets() }
            val pending = async { adoptionRepository.countRequests(AdoptionStatus.PENDING) }
            val articles = async { careArticlesRepository.countArticles() }
            val users = async { profileRepository.countProfiles() }
            val stats = runCatching {
                AdminStats(
                    pets = pets.await().getOrThrow(),
                    pendingRequests = pending.await().getOrThrow(),
                    articles = articles.await().getOrThrow(),
                    users = users.await().getOrThrow()
                )
            }
            _uiState.update {
                it.copy(stats = stats.fold({ s -> UiState.Success(s) }, { e -> UiState.Error(e.toUserMessage()) }))
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = miauMateApp().container
                AdminDashboardViewModel(
                    c.authRepository, c.profileRepository, c.petsRepository,
                    c.adoptionRepository, c.careArticlesRepository
                )
            }
        }
    }
}
