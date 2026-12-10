package com.example.miaumate.feature.pets

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.supabase.SupabaseBuckets
import com.example.miaumate.core.util.NotAuthenticatedException
import com.example.miaumate.core.util.Validators
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.data.repository.StorageRepository
import com.example.miaumate.data.repository.UploadedImage
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel fitur Pets: daftar, detail, dan tambah hewan.
 * Setiap layar memakai state-nya sendiri (list/detail/add).
 */
class PetsViewModel(
    private val petsRepository: PetsRepository,
    private val storageRepository: StorageRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(PetsListUiState())
    val listState: StateFlow<PetsListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(PetDetailUiState())
    val detailState: StateFlow<PetDetailUiState> = _detailState.asStateFlow()

    private val _addState = MutableStateFlow(AddPetUiState())
    val addState: StateFlow<AddPetUiState> = _addState.asStateFlow()

    // ---------- Daftar ----------

    private var listStarted = false

    /**
     * Dipanggil setiap kali layar daftar tampil. Pertama kali memakai filter [initialSpecies]
     * (mis. dari kategori di Home); selanjutnya memuat ulang dengan filter yang sedang aktif,
     * sehingga hewan yang baru ditambahkan langsung muncul.
     */
    fun onListShown(initialSpecies: String?) {
        if (!listStarted) {
            listStarted = true
            loadPets(initialSpecies)
        } else {
            loadPets()
        }
    }

    /** Muat daftar hewan. Data lama tetap ditampilkan selama memuat ulang. */
    fun loadPets(species: String? = _listState.value.selectedSpecies) {
        viewModelScope.launch {
            _listState.update {
                val keepData = it.pets is UiState.Success && it.selectedSpecies == species
                it.copy(
                    selectedSpecies = species,
                    pets = if (keepData) it.pets else UiState.Loading,
                    isRefreshing = keepData
                )
            }
            val result = petsRepository.getPets(species)
            _listState.update { state ->
                // Abaikan hasil lama bila filter sudah diganti user.
                if (state.selectedSpecies != species) return@update state
                state.copy(
                    isRefreshing = false,
                    pets = result.fold(
                        onSuccess = { pets -> if (pets.isEmpty()) UiState.Empty else UiState.Success(pets) },
                        onFailure = { e -> UiState.Error(e.toUserMessage()) }
                    )
                )
            }
        }
    }

    fun selectSpecies(species: String?) {
        if (species == _listState.value.selectedSpecies && _listState.value.pets !is UiState.Error) return
        loadPets(species)
    }

    // ---------- Detail ----------

    fun loadPet(petId: String) {
        viewModelScope.launch {
            _detailState.value = PetDetailUiState(currentUserId = authRepository.currentUser()?.id)
            petsRepository.getPetById(petId)
                .onSuccess { pet -> _detailState.update { it.copy(pet = UiState.Success(pet)) } }
                .onFailure { e -> _detailState.update { it.copy(pet = UiState.Error(e.toUserMessage())) } }
        }
    }

    /**
     * Hapus hewan beserta fotonya. Tombol hanya tampil untuk pemilik/admin,
     * dan RLS di database tetap menolak bila user tidak berhak.
     */
    fun deletePet() {
        val pet = (_detailState.value.pet as? UiState.Success)?.data ?: return
        if (_detailState.value.isDeleting) return
        viewModelScope.launch {
            _detailState.update { it.copy(isDeleting = true, deleteError = null) }
            petsRepository.deletePet(pet.id)
                .onSuccess {
                    storageRepository.deleteImageByUrl(SupabaseBuckets.PET_PHOTOS, pet.imageUrl)
                    _detailState.update { it.copy(isDeleting = false, isDeleted = true) }
                }
                .onFailure { e -> _detailState.update { it.copy(isDeleting = false, deleteError = e.toUserMessage()) } }
        }
    }

    // ---------- Edit hewan ----------

    /** Isi form dengan data hewan yang akan diedit. */
    fun startEdit(petId: String) {
        if (_addState.value.editingPetId == petId) return
        viewModelScope.launch {
            _addState.value = AddPetUiState(editingPetId = petId, isLoadingPet = true)
            petsRepository.getPetById(petId)
                .onSuccess { pet ->
                    _addState.value = AddPetUiState(
                        editingPetId = pet.id,
                        existingImageUrl = pet.imageUrl,
                        name = pet.name,
                        species = pet.species,
                        breed = pet.breed,
                        age = pet.age.toString(),
                        gender = pet.gender,
                        description = pet.description,
                        location = pet.location,
                        status = pet.status
                    )
                }
                .onFailure { e ->
                    _addState.update { it.copy(isLoadingPet = false, loadError = e.toUserMessage()) }
                }
        }
    }

    fun onStatusChange(value: String) = _addState.update { it.copy(status = value, errorMessage = null) }

    // ---------- Tambah hewan ----------

    fun onNameChange(value: String) = _addState.update { it.copy(name = value, nameError = null, errorMessage = null) }
    fun onSpeciesChange(value: String) = _addState.update { it.copy(species = value, errorMessage = null) }
    fun onBreedChange(value: String) = _addState.update { it.copy(breed = value, breedError = null, errorMessage = null) }
    fun onAgeChange(value: String) =
        _addState.update { it.copy(age = value.filter(Char::isDigit).take(3), ageError = null, errorMessage = null) }
    fun onGenderChange(value: String) = _addState.update { it.copy(gender = value, errorMessage = null) }
    fun onDescriptionChange(value: String) =
        _addState.update { it.copy(description = value, descriptionError = null, errorMessage = null) }
    fun onLocationChange(value: String) =
        _addState.update { it.copy(location = value, locationError = null, errorMessage = null) }
    fun onPhotoSelected(uri: Uri?) {
        if (uri != null) _addState.update { it.copy(photoUri = uri, photoError = null, errorMessage = null) }
    }

    fun submitPet() {
        val form = _addState.value
        if (form.isSubmitting) return
        val validated = form.copy(
            nameError = Validators.required(form.name, "Nama", minLength = 2, maxLength = 50),
            breedError = Validators.required(form.breed, "Ras", minLength = 2, maxLength = 50),
            ageError = Validators.ageMonths(form.age),
            descriptionError = Validators.required(form.description, "Deskripsi", minLength = 20, maxLength = 1000),
            locationError = Validators.required(form.location, "Lokasi", minLength = 3, maxLength = 100),
            // Saat edit, foto lama boleh dipakai bila tidak memilih foto baru.
            photoError = if (form.photoUri == null && form.existingImageUrl.isNullOrBlank()) "Foto hewan wajib dipilih" else null
        )
        val hasError = listOf(
            validated.nameError, validated.breedError, validated.ageError,
            validated.descriptionError, validated.locationError, validated.photoError
        ).any { it != null }
        if (hasError) {
            _addState.value = validated
            return
        }
        val editingId = form.editingPetId
        if (editingId != null) {
            submitEdit(editingId, form)
            return
        }
        val photoUri = form.photoUri ?: return

        viewModelScope.launch {
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _addState.update { it.copy(errorMessage = NotAuthenticatedException().toUserMessage()) }
                return@launch
            }
            _addState.update { it.copy(isSubmitting = true, progressMessage = "Mengunggah foto...", errorMessage = null) }

            // 1. Upload foto ke Storage: pet-photos/<uid>/<nama-unik>.jpg
            val uploaded = storageRepository.uploadImage(SupabaseBuckets.PET_PHOTOS, userId, photoUri).getOrElse { e ->
                _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                return@launch
            }

            // 2. Simpan data hewan beserta URL foto ke tabel pets
            _addState.update { it.copy(progressMessage = "Menyimpan data hewan...") }
            val newPet = NewPet(
                ownerId = userId,
                name = form.name.trim(),
                species = form.species,
                breed = form.breed.trim(),
                age = form.age.trim().toInt(),
                gender = form.gender,
                description = form.description.trim(),
                location = form.location.trim(),
                imageUrl = uploaded.publicUrl
            )
            petsRepository.addPet(newPet)
                .onSuccess { pet ->
                    _addState.value = AddPetUiState(savedPetId = pet.id)
                }
                .onFailure { e ->
                    // Hapus foto yang sudah terunggah agar tidak menjadi file yatim.
                    storageRepository.deleteImage(uploaded)
                    _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                }
        }
    }

    private fun submitEdit(petId: String, form: AddPetUiState) {
        viewModelScope.launch {
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _addState.update { it.copy(errorMessage = NotAuthenticatedException().toUserMessage()) }
                return@launch
            }
            _addState.update { it.copy(isSubmitting = true, errorMessage = null) }

            // Foto baru (opsional) diunggah ke folder milik user yang sedang mengedit.
            var uploaded: UploadedImage? = null
            val newPhoto = form.photoUri
            if (newPhoto != null) {
                _addState.update { it.copy(progressMessage = "Mengunggah foto baru...") }
                uploaded = storageRepository.uploadImage(SupabaseBuckets.PET_PHOTOS, userId, newPhoto).getOrElse { e ->
                    _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                    return@launch
                }
            }

            _addState.update { it.copy(progressMessage = "Menyimpan perubahan...") }
            val update = PetUpdate(
                name = form.name.trim(),
                species = form.species,
                breed = form.breed.trim(),
                age = form.age.trim().toInt(),
                gender = form.gender,
                description = form.description.trim(),
                location = form.location.trim(),
                imageUrl = uploaded?.publicUrl ?: form.existingImageUrl,
                status = form.status
            )
            petsRepository.updatePet(petId, update)
                .onSuccess { pet ->
                    // Foto lama dihapus hanya setelah data baru tersimpan.
                    if (uploaded != null) storageRepository.deleteImageByUrl(SupabaseBuckets.PET_PHOTOS, form.existingImageUrl)
                    _addState.value = AddPetUiState(savedPetId = pet.id)
                }
                .onFailure { e ->
                    uploaded?.let { storageRepository.deleteImage(it) }
                    _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                PetsViewModel(container.petsRepository, container.storageRepository, container.authRepository)
            }
        }
    }
}
