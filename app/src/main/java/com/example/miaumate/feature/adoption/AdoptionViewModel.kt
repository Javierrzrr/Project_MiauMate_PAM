package com.example.miaumate.feature.adoption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.util.DuplicateRequestException
import com.example.miaumate.core.util.NotAuthenticatedException
import com.example.miaumate.core.util.Validators
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.feature.pets.PetsRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel fitur Adoption: form pengajuan dan riwayat pengajuan. */
class AdoptionViewModel(
    private val adoptionRepository: AdoptionRepository,
    private val petsRepository: PetsRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _formState = MutableStateFlow(AdoptionFormUiState())
    val formState: StateFlow<AdoptionFormUiState> = _formState.asStateFlow()

    private val _myRequestsState = MutableStateFlow(MyRequestsUiState())
    val myRequestsState: StateFlow<MyRequestsUiState> = _myRequestsState.asStateFlow()

    // ---------- Form pengajuan ----------

    /** Muat hewan yang dipilih dan cek apakah user sudah pernah mengajukan. */
    fun loadForm(petId: String) {
        viewModelScope.launch {
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _formState.value = AdoptionFormUiState(pet = UiState.Error(NotAuthenticatedException().toUserMessage()))
                return@launch
            }
            _formState.value = AdoptionFormUiState(pet = UiState.Loading)
            val petResult = async { petsRepository.getPetById(petId) }
            val requestedResult = async { adoptionRepository.hasRequested(petId, userId) }

            val pet = petResult.await().getOrElse { e ->
                _formState.update { it.copy(pet = UiState.Error(e.toUserMessage())) }
                return@launch
            }
            val alreadyRequested = requestedResult.await().getOrElse { e ->
                _formState.update { it.copy(pet = UiState.Error(e.toUserMessage())) }
                return@launch
            }
            _formState.update {
                it.copy(pet = UiState.Success(pet), alreadyRequested = alreadyRequested, isOwnPet = pet.ownerId == userId)
            }
        }
    }

    fun onReasonChange(value: String) = _formState.update { it.copy(reason = value, reasonError = null, errorMessage = null) }

    fun onContactChange(value: String) =
        _formState.update {
            it.copy(contact = value.filter { c -> c.isDigit() || c == '+' }.take(15), contactError = null, errorMessage = null)
        }

    fun submitRequest() {
        val form = _formState.value
        val pet = (form.pet as? UiState.Success)?.data ?: return
        if (form.isSubmitting || form.alreadyRequested || form.isOwnPet) return

        val reasonError = Validators.required(form.reason, "Alasan adopsi", minLength = 30, maxLength = 1000)
        val contactError = Validators.phone(form.contact)
        if (reasonError != null || contactError != null) {
            _formState.update { it.copy(reasonError = reasonError, contactError = contactError) }
            return
        }

        viewModelScope.launch {
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _formState.update { it.copy(errorMessage = NotAuthenticatedException().toUserMessage()) }
                return@launch
            }
            _formState.update { it.copy(isSubmitting = true, errorMessage = null) }
            adoptionRepository.createRequest(
                NewAdoptionRequest(
                    petId = pet.id,
                    applicantId = userId,
                    reason = form.reason.trim(),
                    contact = form.contact.trim(),
                    status = AdoptionStatus.PENDING
                )
            )
                .onSuccess {
                    _formState.update { it.copy(isSubmitting = false, isSubmitted = true) }
                }
                .onFailure { e ->
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            alreadyRequested = e is DuplicateRequestException || it.alreadyRequested,
                            errorMessage = e.toUserMessage()
                        )
                    }
                }
        }
    }

    // ---------- Riwayat pengajuan ----------

    fun loadMyRequests() {
        viewModelScope.launch {
            val hasData = _myRequestsState.value.requests is UiState.Success
            _myRequestsState.update {
                it.copy(requests = if (hasData) it.requests else UiState.Loading, isRefreshing = hasData)
            }
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _myRequestsState.value = MyRequestsUiState(requests = UiState.Error(NotAuthenticatedException().toUserMessage()))
                return@launch
            }
            val result = runCatching {
                val requests = adoptionRepository.getMyRequests(userId).getOrThrow()
                val pets = petsRepository.getPetsByIds(requests.map { it.petId }.distinct()).getOrThrow()
                    .associateBy { it.id }
                requests.map { MyAdoptionRequest(request = it, pet = pets[it.petId]) }
            }
            _myRequestsState.value = MyRequestsUiState(
                isRefreshing = false,
                requests = result.fold(
                    onSuccess = { items -> if (items.isEmpty()) UiState.Empty else UiState.Success(items) },
                    onFailure = { e -> UiState.Error(e.toUserMessage()) }
                )
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                AdoptionViewModel(container.adoptionRepository, container.petsRepository, container.authRepository)
            }
        }
    }
}
