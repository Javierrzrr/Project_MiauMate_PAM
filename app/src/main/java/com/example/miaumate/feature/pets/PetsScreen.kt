package com.example.miaumate.feature.pets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.EmptyContent
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme

@Composable
fun PetsScreen(
    initialSpecies: String?,
    onPetClick: (String) -> Unit,
    onAddPet: () -> Unit,
    /** Judul layar; admin memakai "Kelola Hewan". */
    title: String = "Adopsi",
    subtitle: String = "Temukan hewan yang menunggu rumah baru",
    /** null = tanpa tombol kembali (tab utama member). */
    onBack: (() -> Unit)? = null,
    viewModel: PetsViewModel = viewModel(factory = PetsViewModel.Factory)
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()
    // Muat (ulang) setiap kali layar tampil, mis. setelah kembali dari Tambah Hewan.
    LaunchedEffect(Unit) { viewModel.onListShown(initialSpecies) }
    PetsContent(
        state = state,
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        onSpeciesSelected = viewModel::selectSpecies,
        onRefresh = { viewModel.loadPets() },
        onPetClick = onPetClick,
        onAddPet = onAddPet
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PetsContent(
    state: PetsListUiState,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    onSpeciesSelected: (String?) -> Unit,
    onRefresh: () -> Unit,
    onPetClick: (String) -> Unit,
    onAddPet: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddPet,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tambah Hewan") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            SpeciesFilterRow(selected = state.selectedSpecies, onSelected = onSpeciesSelected)
            when (val pets = state.pets) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> EmptyContent(
                    title = "Belum ada hewan",
                    message = if (state.selectedSpecies == null) "Jadilah yang pertama membuka adopsi untuk hewan yang membutuhkan rumah."
                    else "Belum ada ${state.selectedSpecies.lowercase()} yang terdaftar untuk diadopsi.",
                    actionLabel = "Tambah Hewan",
                    onAction = onAddPet
                )
                is UiState.Error -> ErrorContent(message = pets.message, onRetry = onRefresh)
                is UiState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(pets.data, key = { it.id }) { pet ->
                            PetCard(pet = pet, onClick = { onPetClick(pet.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeciesFilterRow(selected: String?, onSelected: (String?) -> Unit) {
    val options = listOf<String?>(null) + PetSpecies.all
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { it ?: "semua" }) { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                label = { Text(option ?: "Semua") },
                shape = MaterialTheme.shapes.small
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PetsPreview() {
    MiauMateTheme {
        PetsContent(
            state = PetsListUiState(pets = UiState.Success(listOf(PreviewPet, PreviewPet.copy(id = "2", name = "Bruno", species = PetSpecies.DOG)))),
            title = "Judul", subtitle = "Subjudul", onBack = null,
            onSpeciesSelected = {}, onRefresh = {}, onPetClick = {}, onAddPet = {}
        )
    }
}
