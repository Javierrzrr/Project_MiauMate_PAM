package com.example.miaumate.feature.care

import android.net.Uri
import com.example.miaumate.core.components.UiState

/** State layar daftar artikel. */
data class CareArticlesListUiState(
    val articles: UiState<List<CareArticle>> = UiState.Loading,
    /** null = semua kategori. */
    val selectedCategory: String? = null,
    val isRefreshing: Boolean = false
)

/** State layar detail artikel. */
data class CareArticleDetailUiState(
    val article: UiState<CareArticle> = UiState.Loading,
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
    /** true setelah artikel dihapus; layar menutup diri. */
    val isDeleted: Boolean = false
)

/** State form tambah / edit artikel. */
data class AddCareArticleUiState(
    /** Terisi saat mode edit. */
    val editingArticleId: String? = null,
    val isLoadingArticle: Boolean = false,
    val loadError: String? = null,
    /** Gambar tersimpan yang masih dipakai saat edit; null bila tidak ada atau dihapus user. */
    val existingImageUrl: String? = null,
    /** Gambar awal artikel; dihapus dari Storage bila diganti atau dihapus. */
    val originalImageUrl: String? = null,
    val title: String = "",
    val category: String = CareCategory.NUTRITION,
    val content: String = "",
    val photoUri: Uri? = null,
    val titleError: String? = null,
    val contentError: String? = null,
    val isSubmitting: Boolean = false,
    val progressMessage: String? = null,
    val errorMessage: String? = null,
    /** Id artikel yang berhasil disimpan; layar menutup diri saat terisi. */
    val savedArticleId: String? = null
) {
    val isEditMode: Boolean get() = editingArticleId != null
}
