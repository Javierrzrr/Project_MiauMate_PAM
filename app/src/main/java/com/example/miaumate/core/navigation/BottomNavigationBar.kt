package com.example.miaumate.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import kotlin.reflect.KClass

/** Lima tujuan utama di bottom navigation. */
enum class TopLevelDestination(
    val label: String,
    val route: Any,
    val routeClass: KClass<*>,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("Beranda", HomeRoute, HomeRoute::class, Icons.Filled.Home, Icons.Outlined.Home),
    Adoption("Adopsi", PetsRoute(), PetsRoute::class, Icons.Filled.Pets, Icons.Outlined.Pets),
    MyRequests("Pengajuan", MyRequestsRoute, MyRequestsRoute::class, Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    PetCare("Pet Care", CareRoute, CareRoute::class, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    Profile("Profil", ProfileRoute, ProfileRoute::class, Icons.Filled.Person, Icons.Outlined.Person)
}

/** true bila [destination] adalah salah satu tab utama (bottom bar ditampilkan). */
fun isTopLevelDestination(destination: NavDestination?): Boolean =
    destination != null && TopLevelDestination.entries.any { destination.hasRoute(it.routeClass) }

@Composable
fun BottomNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        TopLevelDestination.entries.forEach { item ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(item.routeClass) } == true
            NavigationBarItem(
                selected = selected,
                onClick = { if (!selected) onNavigate(item) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
