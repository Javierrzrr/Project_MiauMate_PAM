package com.example.miaumate.core.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.miaumate.feature.adoption.AdoptionRequestScreen
import com.example.miaumate.feature.adoption.MyRequestsScreen
import com.example.miaumate.feature.care.CareArticleDetailScreen
import com.example.miaumate.feature.care.CareArticlesScreen
import com.example.miaumate.feature.home.HomeScreen
import com.example.miaumate.feature.pets.AddPetScreen
import com.example.miaumate.feature.pets.PetDetailScreen
import com.example.miaumate.feature.pets.PetsScreen
import com.example.miaumate.feature.profile.ProfileScreen

/**
 * Dashboard MEMBER: bottom navigation Beranda, Adopsi, Pengajuan, Pet Care, Profil.
 *
 * Member dapat melihat katalog, menambah hewan, mengedit/menghapus hewan miliknya,
 * mengajukan adopsi, melihat riwayat pengajuannya, dan membaca artikel (tanpa menulis).
 * Pembatasan di UI hanya kenyamanan; penegakan sebenarnya ada di RLS Supabase.
 */
@Composable
fun MemberDashboardScreen(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevelDestination(currentDestination)) {
                BottomNavigationBar(
                    currentDestination = currentDestination,
                    onNavigate = { navController.navigateToTopLevel(it.route) }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MainGraphRoute,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            navigation<MainGraphRoute>(startDestination = HomeRoute) {
                composable<HomeRoute> {
                    HomeScreen(
                        onPetClick = { navController.navigate(PetDetailRoute(it)) },
                        onCategoryClick = { species ->
                            navController.navigateToTopLevel(PetsRoute(species), restoreState = false)
                        },
                        onSeeAllPets = { navController.navigateToTopLevel(PetsRoute()) },
                        onOpenCare = { navController.navigateToTopLevel(CareRoute) },
                        onArticleClick = { navController.navigate(CareArticleDetailRoute(it)) },
                        onOpenProfile = { navController.navigateToTopLevel(ProfileRoute) }
                    )
                }
                composable<PetsRoute> { entry ->
                    PetsScreen(
                        initialSpecies = entry.toRoute<PetsRoute>().species,
                        onPetClick = { navController.navigate(PetDetailRoute(it)) },
                        onAddPet = { navController.navigate(AddPetRoute) }
                    )
                }
                composable<MyRequestsRoute> {
                    MyRequestsScreen(
                        onPetClick = { navController.navigate(PetDetailRoute(it)) },
                        onBrowsePets = { navController.navigateToTopLevel(PetsRoute()) }
                    )
                }
                composable<CareRoute> {
                    // Member hanya membaca artikel: tombol "Tulis Artikel" tidak ditampilkan.
                    CareArticlesScreen(
                        onArticleClick = { navController.navigate(CareArticleDetailRoute(it)) },
                        onAddArticle = null
                    )
                }
                composable<ProfileRoute> {
                    ProfileScreen()
                }

                composable<PetDetailRoute> { entry ->
                    PetDetailScreen(
                        petId = entry.toRoute<PetDetailRoute>().petId,
                        onBack = { navController.popBackStack() },
                        onAdopt = { petId -> navController.navigate(AdoptionRequestRoute(petId)) },
                        onEdit = { petId -> navController.navigate(EditPetRoute(petId)) },
                        onDeleted = { navController.popBackStack() },
                        isAdmin = false
                    )
                }
                composable<AddPetRoute> {
                    AddPetScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable<EditPetRoute> { entry ->
                    AddPetScreen(
                        petId = entry.toRoute<EditPetRoute>().petId,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable<AdoptionRequestRoute> { entry ->
                    AdoptionRequestScreen(
                        petId = entry.toRoute<AdoptionRequestRoute>().petId,
                        onBack = { navController.popBackStack() },
                        onOpenMyRequests = {
                            navController.navigateToTopLevel(MyRequestsRoute, saveState = false, restoreState = false)
                        }
                    )
                }
                composable<CareArticleDetailRoute> { entry ->
                    CareArticleDetailScreen(
                        articleId = entry.toRoute<CareArticleDetailRoute>().articleId,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

/**
 * Pindah ke tab utama: back stack dipangkas sampai Home agar tombol Back selalu kembali ke Home,
 * dan state tiap tab disimpan/dipulihkan.
 */
private fun NavHostController.navigateToTopLevel(
    route: Any,
    saveState: Boolean = true,
    restoreState: Boolean = true
) {
    navigate(route) {
        popUpTo<HomeRoute> { this.saveState = saveState }
        launchSingleTop = true
        this.restoreState = restoreState
    }
}
