package com.example.miaumate.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.EmptyContent
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.PetImage
import com.example.miaumate.core.components.StatusBadge
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatDateTime
import com.example.miaumate.feature.adoption.AdminAdoptionRequest
import com.example.miaumate.feature.adoption.AdoptionRequest
import com.example.miaumate.feature.adoption.AdoptionStatus
import com.example.miaumate.feature.pets.PreviewPet
import com.example.miaumate.feature.profile.UserProfile

@Composable
fun AdminRequestsScreen(
    onBack: () -> Unit,
    onPetClick: (String) -> Unit,
    viewModel: AdminRequestsViewModel = viewModel(factory = AdminRequestsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminRequestsContent(
        state = state,
        onBack = onBack,
        onStatusSelected = viewModel::selectStatus,
        onRefresh = { viewModel.loadRequests() },
        onPetClick = onPetClick,
        onApprove = viewModel::approve,
        onReject = viewModel::reject,
        onMessageShown = viewModel::messageShown
    )
}

/** Aksi yang menunggu konfirmasi admin. */
private data class PendingDecision(val item: AdminAdoptionRequest, val approve: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminRequestsContent(
    state: AdminRequestsUiState,
    onBack: () -> Unit,
    onStatusSelected: (String?) -> Unit,
    onRefresh: () -> Unit,
    onPetClick: (String) -> Unit,
    onApprove: (AdminAdoptionRequest) -> Unit,
    onReject: (AdminAdoptionRequest) -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onMessageShown()
    }
    var decision by remember { mutableStateOf<PendingDecision?>(null) }
    decision?.let { d ->
        val petName = d.item.pet?.name ?: "hewan ini"
        AlertDialog(
            onDismissRequest = { decision = null },
            title = { Text(if (d.approve) "Setujui pengajuan?" else "Tolak pengajuan?") },
            text = {
                Text(
                    if (d.approve) "Pengajuan untuk $petName akan disetujui, hewan ditandai Diadopsi, " +
                        "dan pengajuan lain yang masih menunggu untuk hewan ini akan ditolak."
                    else "Pengajuan untuk $petName akan ditolak."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    decision = null
                    if (d.approve) onApprove(d.item) else onReject(d.item)
                }) { Text(if (d.approve) "Setujui" else "Tolak") }
            },
            dismissButton = { TextButton(onClick = { decision = null }) { Text("Batal") } }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Kelola Pengajuan Adopsi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            StatusFilterRow(selected = state.selectedStatus, onSelected = onStatusSelected)
            when (val requests = state.requests) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> EmptyContent(
                    title = "Tidak ada pengajuan",
                    message = if (state.selectedStatus == null) "Belum ada pengajuan adopsi yang masuk."
                    else "Tidak ada pengajuan berstatus ${state.selectedStatus}."
                )
                is UiState.Error -> ErrorContent(message = requests.message, onRetry = onRefresh)
                is UiState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(requests.data, key = { it.request.id }) { item ->
                            AdminRequestCard(
                                item = item,
                                isProcessing = state.processingId == item.request.id,
                                actionsEnabled = state.processingId == null,
                                onPetClick = { item.pet?.let { onPetClick(it.id) } },
                                onApprove = { decision = PendingDecision(item, approve = true) },
                                onReject = { decision = PendingDecision(item, approve = false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilterRow(selected: String?, onSelected: (String?) -> Unit) {
    val options = listOf<String?>(null) + AdoptionStatus.all
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { it ?: "semua" }) { status ->
            FilterChip(
                selected = status == selected,
                onClick = { onSelected(status) },
                label = { Text(status ?: "Semua") },
                shape = MaterialTheme.shapes.small
            )
        }
    }
}

@Composable
private fun AdminRequestCard(
    item: AdminAdoptionRequest,
    isProcessing: Boolean,
    actionsEnabled: Boolean,
    onPetClick: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val pet = item.pet
    Card(
        onClick = onPetClick,
        enabled = pet != null,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PetImage(
                    imageUrl = pet?.imageUrl,
                    species = pet?.species,
                    breed = pet?.breed,
                    contentDescription = pet?.name,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        pet?.name ?: "Hewan tidak tersedia",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        pet?.let { "${it.species} • status hewan: ${it.status}" } ?: "Data hewan sudah dihapus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Diajukan ${formatDateTime(item.request.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(item.request.status)
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text(
                    item.applicant?.fullName?.takeIf { it.isNotBlank() } ?: "Pengaju tanpa nama",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text(item.request.contact, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text("Alasan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.request.reason, style = MaterialTheme.typography.bodyMedium)

            if (item.request.status == AdoptionStatus.PENDING) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = actionsEnabled,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Tolak") }
                    Button(
                        onClick = onApprove,
                        enabled = actionsEnabled,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (isProcessing) "Memproses..." else "Setujui") }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminRequestsPreview() {
    MiauMateTheme {
        AdminRequestsContent(
            state = AdminRequestsUiState(
                selectedStatus = AdoptionStatus.PENDING,
                requests = UiState.Success(
                    listOf(
                        AdminAdoptionRequest(
                            request = AdoptionRequest(
                                id = "r1", petId = PreviewPet.id, applicantId = "u1",
                                reason = "Saya punya halaman luas dan sudah berpengalaman merawat kucing.",
                                contact = "081234567890", createdAt = "2026-12-09T10:00:00+00:00"
                            ),
                            pet = PreviewPet,
                            applicant = UserProfile(id = "u1", fullName = "Siti Rahma")
                        )
                    )
                )
            ),
            onBack = {}, onStatusSelected = {}, onRefresh = {}, onPetClick = {},
            onApprove = {}, onReject = {}, onMessageShown = {}
        )
    }
}
