package com.example.miaumate.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.adoption.AdminAdoptionRequest
import com.example.miaumate.feature.adoption.AdoptionRepository
import com.example.miaumate.feature.adoption.AdoptionStatus
import com.example.miaumate.feature.pets.PetStatus
import com.example.miaumate.feature.pets.PetsRepository
import com.example.miaumate.feature.profile.ProfileRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Kelola Pengajuan Adopsi (admin): melihat semua pengajuan, menerima, dan menolak.
 * Hak akses ditegakkan RLS (`requests_update_admin`); bila bukan admin, aksi gagal.
 */
class AdminRequestsViewModel(
    private val adoptionRepository: AdoptionRepository,
    private val petsRepository: PetsRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminRequestsUiState(selectedStatus = AdoptionStatus.PENDING))
    val uiState: StateFlow<AdminRequestsUiState> = _uiState.asStateFlow()

    init { loadRequests() }

    fun loadRequests(status: String? = _uiState.value.selectedStatus) {
        viewModelScope.launch {
            _uiState.update {
                val keep = it.requests is UiState.Success && it.selectedStatus == status
                it.copy(
                    selectedStatus = status,
                    requests = if (keep) it.requests else UiState.Loading,
                    isRefreshing = keep
                )
            }
            val result = runCatching {
                val requests = adoptionRepository.getAllRequests(status).getOrThrow()
                val pets = async { petsRepository.getPetsByIds(requests.map { it.petId }.distinct()) }
                val profiles = async { profileRepository.getProfilesByIds(requests.map { it.applicantId }.distinct()) }
                // Data pelengkap boleh gagal; pengajuan tetap ditampilkan.
                val petMap = pets.await().getOrDefault(emptyList()).associateBy { it.id }
                val profileMap = profiles.await().getOrDefault(emptyList()).associateBy { it.id }
                requests.map { AdminAdoptionRequest(it, petMap[it.petId], profileMap[it.applicantId]) }
            }
            _uiState.update { state ->
                if (state.selectedStatus != status) return@update state
                state.copy(
                    isRefreshing = false,
                    requests = result.fold(
                        onSuccess = { list -> if (list.isEmpty()) UiState.Empty else UiState.Success(list) },
                        onFailure = { e -> UiState.Error(e.toUserMessage()) }
                    )
                )
            }
        }
    }

    fun selectStatus(status: String?) {
        if (status == _uiState.value.selectedStatus && _uiState.value.requests !is UiState.Error) return
        loadRequests(status)
    }

    /**
     * Terima pengajuan: status pengajuan → Disetujui, status hewan → Diadopsi,
     * dan pengajuan lain yang masih Menunggu untuk hewan yang sama → Ditolak.
     */
    fun approve(item: AdminAdoptionRequest) {
        if (_uiState.value.processingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(processingId = item.request.id, message = null) }
            val result = runCatching {
                adoptionRepository.updateStatus(item.request.id, AdoptionStatus.APPROVED).getOrThrow()
                if (item.pet != null) petsRepository.updateStatus(item.pet.id, PetStatus.ADOPTED).getOrThrow()
                adoptionRepository.rejectOtherPending(item.request.petId, item.request.id).getOrThrow()
            }
            _uiState.update {
                it.copy(
                    processingId = null,
                    message = result.fold(
                        onSuccess = { rejected ->
                            buildString {
                                append("Pengajuan disetujui")
                                if (item.pet != null) append(". ${item.pet.name} ditandai Diadopsi")
                                if (rejected > 0) append(". $rejected pengajuan lain ditolak otomatis")
                                append(".")
                            }
                        },
                        onFailure = { e -> e.toUserMessage() }
                    )
                )
            }
            loadRequests()
        }
    }

    fun reject(item: AdminAdoptionRequest) {
        if (_uiState.value.processingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(processingId = item.request.id, message = null) }
            val result = adoptionRepository.updateStatus(item.request.id, AdoptionStatus.REJECTED)
            _uiState.update {
                it.copy(
                    processingId = null,
                    message = result.fold({ "Pengajuan ditolak." }, { e -> e.toUserMessage() })
                )
            }
            loadRequests()
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = miauMateApp().container
                AdminRequestsViewModel(c.adoptionRepository, c.petsRepository, c.profileRepository)
            }
        }
    }
}
