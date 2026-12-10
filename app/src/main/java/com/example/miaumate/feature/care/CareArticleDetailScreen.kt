package com.example.miaumate.feature.care

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatDate

@Composable
fun CareArticleDetailScreen(
    articleId: String,
    onBack: () -> Unit,
    /** Admin dapat mengedit/menghapus. Penegakan sebenarnya ada di RLS Supabase. */
    isAdmin: Boolean = false,
    onEdit: (String) -> Unit = {},
    onDeleted: () -> Unit = {},
    viewModel: CareArticlesViewModel = viewModel(factory = CareArticlesViewModel.Factory)
) {
    val state by viewModel.detailState.collectAsStateWithLifecycle()
    LaunchedEffect(articleId) { viewModel.loadArticle(articleId) }
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onDeleted() }
    CareArticleDetailContent(
        state = state,
        canManage = isAdmin,
        onBack = onBack,
        onRetry = { viewModel.loadArticle(articleId) },
        onEdit = { onEdit(articleId) },
        onDelete = viewModel::deleteArticle
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareArticleDetailContent(
    state: CareArticleDetailUiState,
    canManage: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus artikel?") },
            text = { Text("Artikel akan dihapus permanen dan tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") } }
        )
    }
    val loaded = state.article is UiState.Success
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Artikel") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (canManage && loaded) {
                        IconButton(onClick = onEdit, enabled = !state.isDeleting) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit artikel")
                        }
                        IconButton(onClick = { showDeleteDialog = true }, enabled = !state.isDeleting) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Hapus artikel",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
            if (state.deleteError != null) {
                ErrorBanner(state.deleteError, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            when (val article = state.article) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> ErrorContent(message = "Artikel tidak ditemukan.", onRetry = onRetry)
                is UiState.Error -> ErrorContent(message = article.message, onRetry = onRetry)
                is UiState.Success -> ArticleBody(article.data)
            }
        }
    }
}

@Composable
private fun ArticleBody(article: CareArticle) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        if (!article.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Spacer(Modifier.height(20.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoChip(article.category, emphasized = true)
            Spacer(Modifier.width(10.dp))
            Text(
                formatDate(article.createdAt),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(article.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text(article.content, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(32.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun CareArticleDetailPreview() {
    MiauMateTheme {
        CareArticleDetailContent(
            state = CareArticleDetailUiState(UiState.Success(PreviewArticle)),
            canManage = true, onBack = {}, onRetry = {}, onEdit = {}, onDelete = {}
        )
    }
}
