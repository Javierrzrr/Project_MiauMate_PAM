package com.example.miaumate.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.util.displayNameFromEmail
import com.example.miaumate.core.util.toUserMessage
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.feature.care.CareArticlesRepository
import com.example.miaumate.feature.pets.PetsRepository
import com.example.miaumate.miauMateApp
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val petsRepository: PetsRepository,
    private val careArticlesRepository: CareArticlesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(userName = displayNameFromEmail(authRepository.currentUser()?.email))
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Muat rekomendasi hewan dan artikel terbaru dari database. */
    fun loadHome() {
        viewModelScope.launch {
            _uiState.update {
                val hasData = it.recommendedPets is UiState.Success
                it.copy(
                    userName = displayNameFromEmail(authRepository.currentUser()?.email),
                    recommendedPets = if (hasData) it.recommendedPets else UiState.Loading,
                    isRefreshing = hasData
                )
            }
            val pets = async { petsRepository.getRecommendedPets(limit = RECOMMENDATION_LIMIT) }
            val article = async { careArticlesRepository.getArticles(limit = 1) }

            val petsState = pets.await().fold(
                onSuccess = { list -> if (list.isEmpty()) UiState.Empty else UiState.Success(list) },
                onFailure = { e -> UiState.Error(e.toUserMessage()) }
            )
            _uiState.update {
                it.copy(
                    recommendedPets = petsState,
                    latestArticle = article.await().getOrNull()?.firstOrNull(),
                    isRefreshing = false
                )
            }
        }
    }

    companion object {
        private const val RECOMMENDATION_LIMIT = 8

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = miauMateApp().container
                HomeViewModel(container.petsRepository, container.careArticlesRepository, container.authRepository)
            }
        }
    }
}
