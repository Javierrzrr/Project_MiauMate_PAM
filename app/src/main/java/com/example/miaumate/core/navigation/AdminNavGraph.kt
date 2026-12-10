package com.example.miaumate.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.miaumate.feature.admin.AdminDashboardScreen
import com.example.miaumate.feature.admin.AdminMenu
import com.example.miaumate.feature.admin.AdminRequestsScreen
import com.example.miaumate.feature.admin.AdminUsersScreen
import com.example.miaumate.feature.care.AddCareArticleScreen
import com.example.miaumate.feature.care.CareArticleDetailScreen
import com.example.miaumate.feature.care.CareArticlesScreen
import com.example.miaumate.feature.pets.AddPetScreen
import com.example.miaumate.feature.pets.PetDetailScreen
import com.example.miaumate.feature.pets.PetsScreen
import com.example.miaumate.feature.profile.ProfileScreen

/**
 * Navigasi ADMIN. Admin Dashboard menjadi pusat menu:
 * Kelola Hewan, Kelola Pengajuan Adopsi, Kelola Artikel, Kelola Pengguna.
 *
 * Graph ini hanya dibuat bila role dari tabel `profiles` adalah admin. Semua aksi tetap
 * divalidasi RLS Supabase, sehingga member tidak bisa melakukan aksi admin meski memanggil API langsung.
 */
@Composable
fun AdminNavGraph(navController: NavHostController = rememberNavController()) {
    val back: () -> Unit = { navController.popBackStack() }
    NavHost(navController = navController, startDestination = AdminGraphRoute) {
        navigation<AdminGraphRoute>(startDestination = AdminDashboardRoute) {
            composable<AdminDashboardRoute> {
                AdminDashboardScreen(
                    onMenuClick = { menu ->
                        navController.navigate(
                            when (menu) {
                                AdminMenu.PETS -> AdminPetsRoute
                                AdminMenu.REQUESTS -> AdminRequestsRoute
                                AdminMenu.ARTICLES -> AdminArticlesRoute
                                AdminMenu.USERS -> AdminUsersRoute
                            }
                        ) { launchSingleTop = true }
                    },
                    onOpenProfile = { navController.navigate(ProfileRoute) { launchSingleTop = true } }
                )
            }

            // ----- Kelola Hewan -----
            composable<AdminPetsRoute> {
                PetsScreen(
                    initialSpecies = null,
                    title = "Kelola Hewan",
                    subtitle = "Semua hewan yang terdaftar",
                    onBack = back,
                    onPetClick = { navController.navigate(PetDetailRoute(it)) },
                    onAddPet = { navController.navigate(AddPetRoute) }
                )
            }
            composable<PetDetailRoute> { entry ->
                PetDetailScreen(
                    petId = entry.toRoute<PetDetailRoute>().petId,
                    onBack = back,
                    onAdopt = null, // admin mengelola, tidak mengajukan adopsi
                    onEdit = { navController.navigate(EditPetRoute(it)) },
                    onDeleted = back,
                    isAdmin = true
                )
            }
            composable<AddPetRoute> {
                AddPetScreen(onBack = back, onSaved = back)
            }
            composable<EditPetRoute> { entry ->
                AddPetScreen(petId = entry.toRoute<EditPetRoute>().petId, onBack = back, onSaved = back)
            }

            // ----- Kelola Pengajuan Adopsi -----
            composable<AdminRequestsRoute> {
                AdminRequestsScreen(
                    onBack = back,
                    onPetClick = { navController.navigate(PetDetailRoute(it)) }
                )
            }

            // ----- Kelola Artikel -----
            composable<AdminArticlesRoute> {
                CareArticlesScreen(
                    title = "Kelola Artikel",
                    subtitle = "Artikel edukasi Pet Care",
                    onBack = back,
                    onArticleClick = { navController.navigate(CareArticleDetailRoute(it)) },
                    onAddArticle = { navController.navigate(AddCareArticleRoute) }
                )
            }
            composable<CareArticleDetailRoute> { entry ->
                CareArticleDetailScreen(
                    articleId = entry.toRoute<CareArticleDetailRoute>().articleId,
                    onBack = back,
                    isAdmin = true,
                    onEdit = { navController.navigate(EditCareArticleRoute(it)) },
                    onDeleted = back
                )
            }
            composable<AddCareArticleRoute> {
                AddCareArticleScreen(onBack = back, onSaved = back)
            }
            composable<EditCareArticleRoute> { entry ->
                AddCareArticleScreen(
                    articleId = entry.toRoute<EditCareArticleRoute>().articleId,
                    onBack = back,
                    onSaved = back
                )
            }

            // ----- Kelola Pengguna -----
            composable<AdminUsersRoute> {
                AdminUsersScreen(onBack = back)
            }

            composable<ProfileRoute> {
                ProfileScreen()
            }
        }
    }
}
