package com.example.miaumate.feature.pets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.PetImage
import com.example.miaumate.core.components.PrimaryButton
import com.example.miaumate.core.components.StatusBadge
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatAgeMonths
import com.example.miaumate.core.util.formatDate

@Composable
fun PetDetailScreen(
    petId: String,
    onBack: () -> Unit,
    /** null = tombol adopsi tidak ditampilkan (mis. di area admin). */
    onAdopt: ((String) -> Unit)?,
    onEdit: (String) -> Unit,
    onDeleted: () -> Unit,
    /** Admin boleh mengelola semua hewan. Penegakan sebenarnya ada di RLS Supabase. */
    isAdmin: Boolean = false,
    viewModel: PetsViewModel = viewModel(factory = PetsViewModel.Factory)
) {
    val state by viewModel.detailState.collectAsStateWithLifecycle()
    LaunchedEffect(petId) { viewModel.loadPet(petId) }
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onDeleted() }
    PetDetailContent(
        state = state,
        canManage = state.isOwnPet || isAdmin,
        onBack = onBack,
        onRetry = { viewModel.loadPet(petId) },
        onAdopt = onAdopt?.let { adopt -> { adopt(petId) } },
        onEdit = { onEdit(petId) },
        onDelete = viewModel::deletePet
    )
}

@Composable
private fun PetDetailContent(
    state: PetDetailUiState,
    canManage: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAdopt: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            when (val pet = state.pet) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> ErrorContent(message = "Hewan tidak ditemukan.", onRetry = onRetry)
                is UiState.Error -> ErrorContent(message = pet.message, onRetry = onRetry)
                is UiState.Success -> PetDetailBody(
                    pet = pet.data,
                    isOwnPet = state.isOwnPet,
                    canManage = canManage,
                    isDeleting = state.isDeleting,
                    deleteError = state.deleteError,
                    onAdopt = onAdopt,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
            FilledIconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
        }
    }
}

@Composable
private fun PetDetailBody(
    pet: Pet,
    isOwnPet: Boolean,
    canManage: Boolean,
    isDeleting: Boolean,
    deleteError: String?,
    onAdopt: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus ${pet.name}?") },
            text = { Text("Data hewan dan fotonya akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") } }
        )
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            PetImage(
                imageUrl = pet.imageUrl,
                species = pet.species,
                breed = pet.breed,
                contentDescription = "Foto ${pet.name}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            )
            Column(
                modifier = Modifier
                    .offset(y = (-28).dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .fillMaxWidth()
                    .padding(top = 0.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pet.name, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "${pet.species} • ${pet.breed}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(pet.status)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FactTile("Jenis kelamin", pet.gender, Modifier.weight(1f))
                            FactTile("Umur", formatAgeMonths(pet.age), Modifier.weight(1f))
                            FactTile("Jenis", pet.species, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(20.dp))
                        InfoRow(Icons.Outlined.Pets, "Ras", pet.breed)
                        InfoRow(Icons.Outlined.LocationOn, "Lokasi", pet.location)
                        InfoRow(Icons.Outlined.CalendarMonth, "Ditambahkan", formatDate(pet.createdAt))
                        HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Tentang ${pet.name}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(pet.description, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                if (deleteError != null) {
                    ErrorBanner(deleteError)
                    Spacer(Modifier.height(8.dp))
                }
                if (canManage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            enabled = !isDeleting,
                            modifier = Modifier.weight(1f).height(52.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDeleting) "Menghapus..." else "Hapus")
                        }
                        Button(
                            onClick = onEdit,
                            enabled = !isDeleting,
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                    }
                    if (onAdopt != null && !isOwnPet) Spacer(Modifier.height(8.dp))
                }
                when {
                    onAdopt == null -> Unit
                    isOwnPet -> if (!canManage) InfoChip("Ini hewan yang Anda daftarkan", modifier = Modifier.align(Alignment.CenterHorizontally))
                    !pet.isAvailable -> InfoChip("Hewan ini sedang tidak tersedia untuk diadopsi", modifier = Modifier.align(Alignment.CenterHorizontally))
                    else -> PrimaryButton(text = "Ajukan Adopsi", onClick = onAdopt)
                }
            }
        }
    }
}

@Composable
private fun FactTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp).size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PetDetailPreview() {
    MiauMateTheme {
        PetDetailContent(
            state = PetDetailUiState(pet = UiState.Success(PreviewPet), currentUserId = "me"),
            canManage = false, onBack = {}, onRetry = {}, onAdopt = {}, onEdit = {}, onDelete = {}
        )
    }
}
