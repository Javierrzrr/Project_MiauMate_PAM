package com.example.miaumate.core.navigation

import kotlinx.serialization.Serializable

// Rute type-safe untuk Navigation Compose.

// ----- Graph autentikasi (tanpa login) -----
@Serializable data object AuthGraphRoute
@Serializable data object LoginRoute
@Serializable data object RegisterRoute

// ----- Graph member (wajib login, role member) -----
@Serializable data object MainGraphRoute

// Tab bottom navigation
@Serializable data object HomeRoute
/** [species] opsional untuk membuka daftar dengan filter, mis. dari kategori di Home. */
@Serializable data class PetsRoute(val species: String? = null)
@Serializable data object MyRequestsRoute
@Serializable data object CareRoute
@Serializable data object ProfileRoute

// Layar detail/form
@Serializable data class PetDetailRoute(val petId: String)
@Serializable data object AddPetRoute
@Serializable data class AdoptionRequestRoute(val petId: String)
@Serializable data class CareArticleDetailRoute(val articleId: String)
@Serializable data object AddCareArticleRoute
@Serializable data class EditPetRoute(val petId: String)
@Serializable data class EditCareArticleRoute(val articleId: String)

// ----- Graph admin (wajib login + role admin dari tabel profiles) -----
@Serializable data object AdminGraphRoute
@Serializable data object AdminDashboardRoute
@Serializable data object AdminPetsRoute
@Serializable data object AdminRequestsRoute
@Serializable data object AdminArticlesRoute
@Serializable data object AdminUsersRoute
