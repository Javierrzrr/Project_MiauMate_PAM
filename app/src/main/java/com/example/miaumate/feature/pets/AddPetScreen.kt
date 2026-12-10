package com.example.miaumate.feature.pets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.FormTextField
import com.example.miaumate.core.components.PhotoPickerField
import com.example.miaumate.core.components.PrimaryButton
import com.example.miaumate.core.theme.MiauMateTheme

@Composable
fun AddPetScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    /** null = tambah hewan baru; terisi = edit hewan tersebut. */
    petId: String? = null,
    viewModel: PetsViewModel = viewModel(factory = PetsViewModel.Factory)
) {
    val state by viewModel.addState.collectAsStateWithLifecycle()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onPhotoSelected(uri)
    }
    // Mode edit: muat data hewan ke form.
    LaunchedEffect(petId) {
        if (petId != null) viewModel.startEdit(petId)
    }
    LaunchedEffect(state.savedPetId) {
        if (state.savedPetId != null) onSaved()
    }
    AddPetContent(
        state = state,
        onBack = onBack,
        onRetryLoad = { if (petId != null) viewModel.startEdit(petId) },
        onStatusChange = viewModel::onStatusChange,
        onPickPhoto = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onNameChange = viewModel::onNameChange,
        onSpeciesChange = viewModel::onSpeciesChange,
        onBreedChange = viewModel::onBreedChange,
        onAgeChange = viewModel::onAgeChange,
        onGenderChange = viewModel::onGenderChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onLocationChange = viewModel::onLocationChange,
        onSubmit = viewModel::submitPet
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPetContent(
    state: AddPetUiState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onStatusChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onNameChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onBreedChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onGenderChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val enabled = !state.isSubmitting
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditMode) "Edit Hewan" else "Tambah Hewan") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = enabled) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (state.isLoadingPet) {
            LoadingContent(Modifier.padding(padding))
            return@Scaffold
        }
        if (state.loadError != null) {
            ErrorContent(message = state.loadError, onRetry = onRetryLoad, modifier = Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            PhotoPickerField(
                photoUri = state.photoUri,
                existingImageUrl = state.existingImageUrl,
                onPick = onPickPhoto,
                error = state.photoError,
                label = "Pilih foto hewan",
                enabled = enabled
            )
            Spacer(Modifier.height(20.dp))

            if (state.isEditMode) {
                FieldLabel("Status adopsi")
                ChoiceRow(options = PetStatus.all, selected = state.status, onSelected = onStatusChange, enabled = enabled)
                Spacer(Modifier.height(16.dp))
            }

            FieldLabel("Jenis hewan")
            ChoiceRow(options = PetSpecies.all, selected = state.species, onSelected = onSpeciesChange, enabled = enabled)
            Spacer(Modifier.height(16.dp))

            FormTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = "Nama hewan",
                error = state.nameError,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            FormTextField(
                value = state.breed,
                onValueChange = onBreedChange,
                label = "Ras",
                placeholder = "mis. Persia, Domestik, Golden Retriever",
                error = state.breedError,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            FormTextField(
                value = state.age,
                onValueChange = onAgeChange,
                label = "Umur (bulan)",
                placeholder = "mis. 8",
                error = state.ageError,
                supportingText = "Isi dalam bulan. 1 tahun = 12 bulan",
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
            )
            Spacer(Modifier.height(4.dp))
            FieldLabel("Jenis kelamin")
            ChoiceRow(options = PetGender.all, selected = state.gender, onSelected = onGenderChange, enabled = enabled)
            Spacer(Modifier.height(16.dp))
            FormTextField(
                value = state.location,
                onValueChange = onLocationChange,
                label = "Lokasi",
                placeholder = "mis. Bandung, Jawa Barat",
                error = state.locationError,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            FormTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = "Deskripsi",
                placeholder = "Ceritakan sifat, kesehatan, dan riwayat vaksin hewan",
                error = state.descriptionError,
                supportingText = "Minimal 20 karakter (${state.description.trim().length}/1000)",
                enabled = enabled,
                singleLine = false,
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            Spacer(Modifier.height(12.dp))
            if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage)
                Spacer(Modifier.height(12.dp))
            }
            PrimaryButton(text = if (state.isEditMode) "Simpan Perubahan" else "Simpan Hewan", onClick = onSubmit, isLoading = state.isSubmitting)
            if (state.progressMessage != null) {
                Text(
                    state.progressMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChoiceRow(options: List<String>, selected: String, onSelected: (String) -> Unit, enabled: Boolean) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelected(option) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
            ) {
                Text(option)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddPetPreview() {
    MiauMateTheme {
        AddPetContent(
            state = AddPetUiState(name = "Mochi", nameError = null, photoError = "Foto hewan wajib dipilih"),
            onBack = {}, onRetryLoad = {}, onStatusChange = {}, onPickPhoto = {}, onNameChange = {}, onSpeciesChange = {}, onBreedChange = {},
            onAgeChange = {}, onGenderChange = {}, onDescriptionChange = {}, onLocationChange = {}, onSubmit = {}
        )
    }
}
