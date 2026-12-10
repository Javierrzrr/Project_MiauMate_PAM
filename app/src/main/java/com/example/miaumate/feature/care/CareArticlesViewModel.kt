package com.example.miaumate.feature.care

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.supabase.SupabaseBuckets
import com.example.miaumate.core.util.NotAuthenticatedException
import com.example.miaumate.core.util.Validators
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.data.repository.StorageRepository
import com.example.miaumate.data.repository.UploadedImage
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel fitur Pet Care: daftar, detail, tambah, edit, dan hapus artikel. */
class CareArticlesViewModel(
    private val careArticlesRepository: CareArticlesRepository,
    private val storageRepository: StorageRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(CareArticlesListUiState())
    val listState: StateFlow<CareArticlesListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(CareArticleDetailUiState())
    val detailState: StateFlow<CareArticleDetailUiState> = _detailState.asStateFlow()

    private val _addState = MutableStateFlow(AddCareArticleUiState())
    val addState: StateFlow<AddCareArticleUiState> = _addState.asStateFlow()

    // ---------- Daftar ----------

    /** Muat daftar artikel; data lama tetap tampil saat memuat ulang (mis. setelah artikel baru ditambahkan). */
    fun loadArticles(category: String? = _listState.value.selectedCategory) {
        viewModelScope.launch {
            _listState.update {
                val keepData = it.articles is UiState.Success && it.selectedCategory == category
                it.copy(
                    selectedCategory = category,
                    articles = if (keepData) it.articles else UiState.Loading,
                    isRefreshing = keepData
                )
            }
            val result = careArticlesRepository.getArticles(category)
            _listState.update { state ->
                if (state.selectedCategory != category) return@update state
                state.copy(
                    isRefreshing = false,
                    articles = result.fold(
                        onSuccess = { list -> if (list.isEmpty()) UiState.Empty else UiState.Success(list) },
                        onFailure = { e -> UiState.Error(e.toUserMessage()) }
                    )
                )
            }
        }
    }

    fun selectCategory(category: String?) {
        if (category == _listState.value.selectedCategory && _listState.value.articles !is UiState.Error) return
        loadArticles(category)
    }

    // ---------- Detail ----------

    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            _detailState.value = CareArticleDetailUiState(article = UiState.Loading)
            careArticlesRepository.getArticleById(articleId)
                .onSuccess { article -> _detailState.value = CareArticleDetailUiState(UiState.Success(article)) }
                .onFailure { e -> _detailState.value = CareArticleDetailUiState(UiState.Error(e.toUserMessage())) }
        }
    }

    /** Hapus artikel (admin). RLS menolak bila user bukan admin. */
    fun deleteArticle() {
        val article = (_detailState.value.article as? UiState.Success)?.data ?: return
        if (_detailState.value.isDeleting) return
        viewModelScope.launch {
            _detailState.update { it.copy(isDeleting = true, deleteError = null) }
            careArticlesRepository.deleteArticle(article.id)
                .onSuccess {
                    storageRepository.deleteImageByUrl(SupabaseBuckets.CARE_IMAGES, article.imageUrl)
                    _detailState.update { it.copy(isDeleting = false, isDeleted = true) }
                }
                .onFailure { e -> _detailState.update { it.copy(isDeleting = false, deleteError = e.toUserMessage()) } }
        }
    }

    // ---------- Edit artikel ----------

    fun startEdit(articleId: String) {
        if (_addState.value.editingArticleId == articleId) return
        viewModelScope.launch {
            _addState.value = AddCareArticleUiState(editingArticleId = articleId, isLoadingArticle = true)
            careArticlesRepository.getArticleById(articleId)
                .onSuccess { a ->
                    _addState.value = AddCareArticleUiState(
                        editingArticleId = a.id,
                        existingImageUrl = a.imageUrl,
                        originalImageUrl = a.imageUrl,
                        title = a.title,
                        category = a.category,
                        content = a.content
                    )
                }
                .onFailure { e -> _addState.update { it.copy(isLoadingArticle = false, loadError = e.toUserMessage()) } }
        }
    }

    // ---------- Form tambah / edit ----------

    fun onTitleChange(value: String) = _addState.update { it.copy(title = value, titleError = null, errorMessage = null) }
    fun onCategoryChange(value: String) = _addState.update { it.copy(category = value, errorMessage = null) }
    fun onContentChange(value: String) = _addState.update { it.copy(content = value, contentError = null, errorMessage = null) }
    fun onPhotoSelected(uri: Uri?) {
        if (uri != null) _addState.update { it.copy(photoUri = uri, errorMessage = null) }
    }
    fun onRemovePhoto() = _addState.update { it.copy(photoUri = null, existingImageUrl = null) }

    fun submitArticle() {
        val form = _addState.value
        if (form.isSubmitting) return
        val titleError = Validators.required(form.title, "Judul", minLength = 5, maxLength = 120)
        val contentError = Validators.required(form.content, "Isi artikel", minLength = 50, maxLength = 10000)
        if (titleError != null || contentError != null) {
            _addState.update { it.copy(titleError = titleError, contentError = contentError) }
            return
        }

        viewModelScope.launch {
            val userId = authRepository.currentUser()?.id
            if (userId == null) {
                _addState.update { it.copy(errorMessage = NotAuthenticatedException().toUserMessage()) }
                return@launch
            }
            _addState.update { it.copy(isSubmitting = true, errorMessage = null) }

            // Gambar bersifat opsional.
            var uploaded: UploadedImage? = null
            val photoUri = form.photoUri
            if (photoUri != null) {
                _addState.update { it.copy(progressMessage = "Mengunggah gambar...") }
                uploaded = storageRepository.uploadImage(SupabaseBuckets.CARE_IMAGES, userId, photoUri).getOrElse { e ->
                    _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                    return@launch
                }
            }

            _addState.update { it.copy(progressMessage = "Menyimpan artikel...") }
            val editingId = form.editingArticleId
            val result = if (editingId != null) {
                careArticlesRepository.updateArticle(
                    editingId,
                    CareArticleUpdate(
                        title = form.title.trim(),
                        content = form.content.trim(),
                        category = form.category,
                        imageUrl = uploaded?.publicUrl ?: form.existingImageUrl
                    )
                )
            } else {
                careArticlesRepository.addArticle(
                    NewCareArticle(
                        authorId = userId,
                        title = form.title.trim(),
                        content = form.content.trim(),
                        category = form.category,
                        imageUrl = uploaded?.publicUrl
                    )
                )
            }
            result
                .onSuccess { article ->
                    // Saat edit: gambar lama dihapus hanya bila diganti/dihapus dan data baru sudah tersimpan.
                    val original = form.originalImageUrl
                    if (original != null && original != article.imageUrl) {
                        storageRepository.deleteImageByUrl(SupabaseBuckets.CARE_IMAGES, original)
                    }
                    _addState.value = AddCareArticleUiState(savedArticleId = article.id)
                }
                .onFailure { e ->
                    uploaded?.let { storageRepository.deleteImage(it) }
                    _addState.update { it.copy(isSubmitting = false, progressMessage = null, errorMessage = e.toUserMessage()) }
                }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                CareArticlesViewModel(container.careArticlesRepository, container.storageRepository, container.authRepository)
            }
        }
    }
}
