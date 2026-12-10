package com.example.miaumate.feature.care

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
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
fun AddCareArticleScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    /** null = tulis artikel baru; terisi = edit artikel tersebut. */
    articleId: String? = null,
    viewModel: CareArticlesViewModel = viewModel(factory = CareArticlesViewModel.Factory)
) {
    val state by viewModel.addState.collectAsStateWithLifecycle()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onPhotoSelected(uri)
    }
    LaunchedEffect(articleId) {
        if (articleId != null) viewModel.startEdit(articleId)
    }
    LaunchedEffect(state.savedArticleId) {
        if (state.savedArticleId != null) onSaved()
    }
    AddCareArticleContent(
        state = state,
        onBack = onBack,
        onRetryLoad = { if (articleId != null) viewModel.startEdit(articleId) },
        onPickPhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRemovePhoto = viewModel::onRemovePhoto,
        onTitleChange = viewModel::onTitleChange,
        onCategoryChange = viewModel::onCategoryChange,
        onContentChange = viewModel::onContentChange,
        onSubmit = viewModel::submitArticle
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCareArticleContent(
    state: AddCareArticleUiState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val enabled = !state.isSubmitting
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditMode) "Edit Artikel" else "Tulis Artikel") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = enabled) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (state.isLoadingArticle) {
            LoadingContent(Modifier.padding(padding))
            return@Scaffold
        }
        if (state.loadError != null) {
            ErrorContent(message = state.loadError, onRetry = onRetryLoad, modifier = Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier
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
                label = "Tambahkan gambar (opsional)",
                enabled = enabled
            )
            if (state.photoUri != null || state.existingImageUrl != null) {
                TextButton(onClick = onRemovePhoto, enabled = enabled) { Text("Hapus gambar") }
            }
            Spacer(Modifier.height(16.dp))

            Text("Kategori", style = MaterialTheme.typography.titleSmall)
            LazyRow(
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CareCategory.all, key = { it }) { category ->
                    FilterChip(
                        selected = category == state.category,
                        onClick = { onCategoryChange(category) },
                        enabled = enabled,
                        label = { Text(category) },
                        shape = MaterialTheme.shapes.small
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            FormTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = "Judul artikel",
                error = state.titleError,
                enabled = enabled,
                singleLine = false,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            FormTextField(
                value = state.content,
                onValueChange = onContentChange,
                label = "Isi artikel",
                placeholder = "Tuliskan tips perawatan secara jelas dan runtut",
                error = state.contentError,
                supportingText = "Minimal 50 karakter (${state.content.trim().length})",
                enabled = enabled,
                singleLine = false,
                minLines = 8,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            Spacer(Modifier.height(12.dp))
            if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage)
                Spacer(Modifier.height(12.dp))
            }
            PrimaryButton(text = if (state.isEditMode) "Simpan Perubahan" else "Terbitkan Artikel", onClick = onSubmit, isLoading = state.isSubmitting)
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

@Preview(showBackground = true)
@Composable
private fun AddCareArticlePreview() {
    MiauMateTheme {
        AddCareArticleContent(
            state = AddCareArticleUiState(title = "Tips memandikan kucing", contentError = "Isi artikel minimal 50 karakter"),
            onBack = {}, onRetryLoad = {}, onPickPhoto = {}, onRemovePhoto = {}, onTitleChange = {}, onCategoryChange = {}, onContentChange = {}, onSubmit = {}
        )
    }
}
