package com.example.miaumate.feature.adoption

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.FormTextField
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.PetImage
import com.example.miaumate.core.components.PrimaryButton
import com.example.miaumate.core.components.StatusBadge
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatAgeMonths
import com.example.miaumate.feature.pets.Pet
import com.example.miaumate.feature.pets.PetGender
import com.example.miaumate.feature.pets.PetSpecies

@Composable
fun AdoptionRequestScreen(
    petId: String,
    onBack: () -> Unit,
    onOpenMyRequests: () -> Unit,
    viewModel: AdoptionViewModel = viewModel(factory = AdoptionViewModel.Factory)
) {
    val state by viewModel.formState.collectAsStateWithLifecycle()
    LaunchedEffect(petId) { viewModel.loadForm(petId) }
    AdoptionRequestContent(
        state = state,
        onBack = onBack,
        onRetry = { viewModel.loadForm(petId) },
        onReasonChange = viewModel::onReasonChange,
        onContactChange = viewModel::onContactChange,
        onSubmit = viewModel::submitRequest,
        onOpenMyRequests = onOpenMyRequests
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdoptionRequestContent(
    state: AdoptionFormUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onReasonChange: (String) -> Unit,
    onContactChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenMyRequests: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajukan Adopsi") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isSubmitting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (val pet = state.pet) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> ErrorContent(message = "Hewan tidak ditemukan.", onRetry = onRetry)
                is UiState.Error -> ErrorContent(message = pet.message, onRetry = onRetry)
                is UiState.Success -> when {
                    state.isSubmitted -> SubmittedContent(petName = pet.data.name, onOpenMyRequests = onOpenMyRequests, onBack = onBack)
                    else -> FormBody(
                        pet = pet.data,
                        state = state,
                        onReasonChange = onReasonChange,
                        onContactChange = onContactChange,
                        onSubmit = onSubmit,
                        onOpenMyRequests = onOpenMyRequests
                    )
                }
            }
        }
    }
}

@Composable
private fun FormBody(
    pet: Pet,
    state: AdoptionFormUiState,
    onReasonChange: (String) -> Unit,
    onContactChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenMyRequests: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        PetSummaryCard(pet)
        Spacer(Modifier.height(20.dp))

        when {
            state.isOwnPet -> NoticeCard("Anda tidak dapat mengajukan adopsi untuk hewan yang Anda daftarkan sendiri.")
            state.alreadyRequested -> {
                NoticeCard("Anda sudah mengajukan adopsi untuk ${pet.name}. Pantau statusnya di halaman Pengajuan Saya.")
                Spacer(Modifier.height(16.dp))
                PrimaryButton(text = "Lihat Pengajuan Saya", onClick = onOpenMyRequests)
            }
            else -> {
                Text("Data pengajuan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                FormTextField(
                    value = state.reason,
                    onValueChange = onReasonChange,
                    label = "Alasan adopsi",
                    placeholder = "Ceritakan kenapa Anda ingin mengadopsi dan bagaimana Anda akan merawatnya",
                    error = state.reasonError,
                    supportingText = "Minimal 30 karakter (${state.reason.trim().length}/1000)",
                    enabled = !state.isSubmitting,
                    singleLine = false,
                    minLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                FormTextField(
                    value = state.contact,
                    onValueChange = onContactChange,
                    label = "Nomor kontak (WhatsApp/HP)",
                    placeholder = "081234567890",
                    error = state.contactError,
                    enabled = !state.isSubmitting,
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done)
                )
                Spacer(Modifier.height(12.dp))
                if (state.errorMessage != null) {
                    ErrorBanner(state.errorMessage)
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(text = "Kirim Pengajuan", onClick = onSubmit, isLoading = state.isSubmitting)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pemilik hewan akan meninjau pengajuan Anda. Status awal pengajuan adalah Menunggu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PetSummaryCard(pet: Pet) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PetImage(
                imageUrl = pet.imageUrl,
                species = pet.species,
                breed = pet.breed,
                contentDescription = "Foto ${pet.name}",
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(pet.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${pet.species} • ${pet.breed} • ${formatAgeMonths(pet.age)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(pet.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(pet.status)
        }
    }
}

@Composable
private fun NoticeCard(message: String) {
    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
private fun SubmittedContent(petName: String, onOpenMyRequests: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Text("Pengajuan terkirim!", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pengajuan adopsi untuk $petName berhasil dikirim dengan status Menunggu. " +
                "Kami akan memberi kabar setelah pemilik meninjau pengajuan Anda.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton(text = "Lihat Pengajuan Saya", onClick = onOpenMyRequests)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke detail hewan") }
    }
}

@Preview(showBackground = true)
@Composable
private fun AdoptionRequestPreview() {
    MiauMateTheme {
        AdoptionRequestContent(
            state = AdoptionFormUiState(
                pet = UiState.Success(
                    Pet(
                        id = "1", ownerId = "o", name = "Mochi", species = PetSpecies.CAT, breed = "Domestik", age = 8,
                        gender = PetGender.FEMALE, description = "", location = "Bandung"
                    )
                ),
                reasonError = "Alasan adopsi minimal 30 karakter"
            ),
            onBack = {}, onRetry = {}, onReasonChange = {}, onContactChange = {}, onSubmit = {}, onOpenMyRequests = {}
        )
    }
}
