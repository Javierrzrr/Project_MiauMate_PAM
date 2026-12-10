package com.example.miaumate.feature.home

import com.example.miaumate.core.components.UiState
import com.example.miaumate.feature.care.CareArticle
import com.example.miaumate.feature.pets.Pet

data class HomeUiState(
    val userName: String = "",
    val recommendedPets: UiState<List<Pet>> = UiState.Loading,
    /** Artikel terbaru untuk shortcut Pet Care; null bila belum ada / gagal dimuat. */
    val latestArticle: CareArticle? = null,
    val isRefreshing: Boolean = false
)
