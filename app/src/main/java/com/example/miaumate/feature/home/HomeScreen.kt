package com.example.miaumate.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.CatIllustration
import com.example.miaumate.core.components.DogIllustration
import com.example.miaumate.core.components.MiauMateLogo
import com.example.miaumate.core.components.SectionHeader
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.feature.care.CareArticle
import com.example.miaumate.feature.pets.Pet
import com.example.miaumate.feature.pets.PetCompactCard
import com.example.miaumate.feature.pets.PetGender
import com.example.miaumate.feature.pets.PetSpecies

@Composable
fun HomeScreen(
    onPetClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onSeeAllPets: () -> Unit,
    onOpenCare: () -> Unit,
    onArticleClick: (String) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadHome() }
    HomeContent(
        state = state,
        onRefresh = viewModel::loadHome,
        onPetClick = onPetClick,
        onCategoryClick = onCategoryClick,
        onSeeAllPets = onSeeAllPets,
        onOpenCare = onOpenCare,
        onArticleClick = onArticleClick,
        onOpenProfile = onOpenProfile
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onPetClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onSeeAllPets: () -> Unit,
    onOpenCare: () -> Unit,
    onArticleClick: (String) -> Unit,
    onOpenProfile: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "header") {
                    HomeHeader(userName = state.userName, onOpenProfile = onOpenProfile)
                }
                item(key = "banner") {
                    HeroBanner(onAdoptNow = onSeeAllPets, modifier = Modifier.padding(horizontal = 20.dp))
                }
                item(key = "categories") {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        SectionHeader("Kategori")
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CategoryCard(
                                title = "Kucing",
                                subtitle = "Si manja berbulu",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { onCategoryClick(PetSpecies.CAT) },
                                modifier = Modifier.weight(1f)
                            ) { CatIllustration(Modifier.size(72.dp)) }
                            CategoryCard(
                                title = "Anjing",
                                subtitle = "Sahabat setia",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { onCategoryClick(PetSpecies.DOG) },
                                modifier = Modifier.weight(1f)
                            ) { DogIllustration(Modifier.size(72.dp)) }
                        }
                    }
                }
                item(key = "recommendations") {
                    Column {
                        SectionHeader(
                            title = "Rekomendasi untukmu",
                            actionLabel = "Lihat semua",
                            onAction = onSeeAllPets,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        RecommendationSection(state = state.recommendedPets, onPetClick = onPetClick, onRetry = onRefresh)
                    }
                }
                item(key = "care") {
                    CareShortcutCard(
                        latestArticle = state.latestArticle,
                        onOpenCare = onOpenCare,
                        onArticleClick = onArticleClick,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(userName: String, onOpenProfile: () -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiauMateLogo(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    userName.firstOrNull()?.uppercase() ?: "M",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Halo, $userName!",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            "Siap bertemu sahabat berbulu barumu hari ini?",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HeroBanner(onAdoptNow: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Box(Modifier.fillMaxWidth()) {
            // Dekorasi lingkaran lembut
            Box(
                Modifier
                    .size(180.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 50.dp, y = (-40).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            )
            Row(
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Adopsi, jangan beli.",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Kucing dan anjing di sekitarmu menunggu rumah yang penuh kasih.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onAdoptNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("Adopsi Sekarang")
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CatIllustration(Modifier.size(84.dp))
                    DogIllustration(Modifier.size(84.dp).offset(y = (-12).dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: @Composable () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            illustration()
        }
    }
}

@Composable
private fun RecommendationSection(state: UiState<List<Pet>>, onPetClick: (String) -> Unit, onRetry: () -> Unit) {
    when (state) {
        UiState.Loading -> Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }

        UiState.Empty -> InlineMessage("Belum ada hewan yang tersedia untuk diadopsi.")

        is UiState.Error -> InlineMessage(state.message, actionLabel = "Coba lagi", onAction = onRetry)

        is UiState.Success -> LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.data, key = { it.id }) { pet ->
                PetCompactCard(pet = pet, onClick = { onPetClick(pet.id) })
            }
        }
    }
}

@Composable
private fun InlineMessage(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun CareShortcutCard(
    latestArticle: CareArticle?,
    onOpenCare: () -> Unit,
    onArticleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onOpenCare,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.18f)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Pet Care", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondary)
                    Text(
                        "Tips nutrisi, kesehatan, dan perawatan harian",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f)
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Buka Pet Care", tint = MaterialTheme.colorScheme.onSecondary)
            }
            if (latestArticle != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    onClick = { onArticleClick(latestArticle.id) },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            "Artikel terbaru • ${latestArticle.category}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            latestArticle.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun HomePreview() {
    MiauMateTheme {
        HomeContent(
            state = HomeUiState(
                userName = "Budi",
                recommendedPets = UiState.Success(
                    listOf(
                        Pet("1", "o", "Mochi", PetSpecies.CAT, "Domestik", 8, PetGender.FEMALE, "", "Bandung"),
                        Pet("2", "o", "Bruno", PetSpecies.DOG, "Golden", 24, PetGender.MALE, "", "Jakarta")
                    )
                )
            ),
            onRefresh = {}, onPetClick = {}, onCategoryClick = {}, onSeeAllPets = {},
            onOpenCare = {}, onArticleClick = {}, onOpenProfile = {}
        )
    }
}
