package com.example.miaumate.feature.adoption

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

@Composable
fun MyRequestsScreen(
    onPetClick: (String) -> Unit,
    onBrowsePets: () -> Unit,
    viewModel: AdoptionViewModel = viewModel(factory = AdoptionViewModel.Factory)
) {
    val state by viewModel.myRequestsState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadMyRequests() }
    MyRequestsContent(
        state = state,
        onRefresh = viewModel::loadMyRequests,
        onPetClick = onPetClick,
        onBrowsePets = onBrowsePets
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyRequestsContent(
    state: MyRequestsUiState,
    onRefresh: () -> Unit,
    onPetClick: (String) -> Unit,
    onBrowsePets: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pengajuan Saya", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Pantau status pengajuan adopsi Anda",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            when (val requests = state.requests) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> EmptyContent(
                    title = "Belum ada pengajuan",
                    message = "Pilih hewan di halaman Adopsi lalu tekan Ajukan Adopsi.",
                    actionLabel = "Cari hewan",
                    onAction = onBrowsePets
                )
                is UiState.Error -> ErrorContent(message = requests.message, onRetry = onRefresh)
                is UiState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(requests.data, key = { it.request.id }) { item ->
                            RequestCard(item = item, onClick = { item.pet?.let { onPetClick(it.id) } })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(item: MyAdoptionRequest, onClick: () -> Unit) {
    val pet = item.pet
    Card(
        onClick = onClick,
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
                        pet?.let { "${it.species} • ${it.location}" } ?: "Data hewan sudah dihapus",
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
            Text("Alasan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.request.reason, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text(item.request.contact, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                statusDescription(item.request.status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun statusDescription(status: String): String = when (status) {
    AdoptionStatus.PENDING -> "Pengajuan sedang ditinjau oleh pemilik hewan."
    AdoptionStatus.APPROVED -> "Selamat! Pemilik akan menghubungi Anda melalui nomor kontak."
    AdoptionStatus.REJECTED -> "Maaf, pengajuan ini belum dapat disetujui."
    else -> "Status: $status"
}

@Preview(showBackground = true)
@Composable
private fun MyRequestsPreview() {
    MiauMateTheme {
        MyRequestsContent(
            state = MyRequestsUiState(
                requests = UiState.Success(
                    listOf(
                        MyAdoptionRequest(
                            AdoptionRequest("1", "p", "a", "Saya sudah lama ingin memelihara kucing.", "081234567890", AdoptionStatus.PENDING, "2026-12-10T08:00:00+00:00"),
                            pet = null
                        )
                    )
                )
            ),
            onRefresh = {}, onPetClick = {}, onBrowsePets = {}
        )
    }
}
