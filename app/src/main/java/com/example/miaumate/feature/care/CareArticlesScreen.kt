package com.example.miaumate.feature.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.miaumate.core.components.EmptyContent
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatDate

@Composable
fun CareArticlesScreen(
    onArticleClick: (String) -> Unit,
    /** null = tombol "Tulis Artikel" disembunyikan (member). RLS tetap menolak insert dari member. */
    onAddArticle: (() -> Unit)?,
    /** Judul layar; admin memakai "Kelola Artikel". */
    title: String = "Pet Care",
    subtitle: String = "Tips merawat hewan peliharaan",
    /** null = tanpa tombol kembali (tab utama member). */
    onBack: (() -> Unit)? = null,
    viewModel: CareArticlesViewModel = viewModel(factory = CareArticlesViewModel.Factory)
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()
    // Memuat ulang setiap kali layar tampil, termasuk setelah artikel baru berhasil ditambahkan.
    LaunchedEffect(Unit) { viewModel.loadArticles() }
    CareArticlesContent(
        state = state,
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        onCategorySelected = viewModel::selectCategory,
        onRefresh = { viewModel.loadArticles() },
        onArticleClick = onArticleClick,
        onAddArticle = onAddArticle
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareArticlesContent(
    state: CareArticlesListUiState,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    onCategorySelected: (String?) -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (String) -> Unit,
    onAddArticle: (() -> Unit)?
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
            if (onAddArticle != null)
            ExtendedFloatingActionButton(
                onClick = onAddArticle,
                icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                text = { Text("Tulis Artikel") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            CategoryFilterRow(selected = state.selectedCategory, onSelected = onCategorySelected)
            when (val articles = state.articles) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> EmptyContent(
                    title = "Belum ada artikel",
                    message = if (state.selectedCategory == null) "Artikel perawatan akan tampil di sini."
                    else "Belum ada artikel kategori ${state.selectedCategory}.",
                    actionLabel = if (onAddArticle != null) "Tulis Artikel" else null,
                    onAction = onAddArticle
                )
                is UiState.Error -> ErrorContent(message = articles.message, onRetry = onRefresh)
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
                        items(articles.data, key = { it.id }) { article ->
                            ArticleCard(article = article, onClick = { onArticleClick(article.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(selected: String?, onSelected: (String?) -> Unit) {
    val options = listOf<String?>(null) + CareCategory.all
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

@Composable
fun ArticleCard(article: CareArticle, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        if (!article.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )
        }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfoChip(article.category, emphasized = true)
                Spacer(Modifier.weight(1f))
                Text(
                    formatDate(article.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(article.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                article.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal val PreviewArticle = CareArticle(
    id = "1",
    authorId = "a",
    title = "5 Makanan yang Aman untuk Anak Kucing",
    content = "Anak kucing membutuhkan nutrisi tinggi protein untuk tumbuh. Pilih makanan khusus kitten dan berikan air bersih setiap hari.",
    category = CareCategory.NUTRITION,
    createdAt = "2026-12-10T08:00:00+00:00"
)

@Preview(showBackground = true)
@Composable
private fun CareArticlesPreview() {
    MiauMateTheme {
        CareArticlesContent(
            state = CareArticlesListUiState(articles = UiState.Success(listOf(PreviewArticle))),
            title = "Judul", subtitle = "Subjudul", onBack = null,
            onCategorySelected = {}, onRefresh = {}, onArticleClick = {}, onAddArticle = {}
        )
    }
}
