package com.example.miaumate.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.MiauMateLogo
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme

/** Menu Admin Dashboard. */
enum class AdminMenu(val title: String, val description: String, val icon: ImageVector) {
    PETS("Kelola Hewan", "Lihat, tambah, edit, dan hapus semua hewan", Icons.Outlined.Pets),
    REQUESTS("Kelola Pengajuan Adopsi", "Terima atau tolak pengajuan adopsi", Icons.AutoMirrored.Outlined.Assignment),
    ARTICLES("Kelola Artikel", "Tulis, edit, dan hapus artikel Pet Care", Icons.AutoMirrored.Outlined.MenuBook),
    USERS("Kelola Pengguna", "Lihat pengguna dan perbarui data profil", Icons.Outlined.Group)
}

@Composable
fun AdminDashboardScreen(
    onMenuClick: (AdminMenu) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: AdminDashboardViewModel = viewModel(factory = AdminDashboardViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Angka diperbarui setiap kali dashboard tampil (mis. setelah memproses pengajuan).
    LaunchedEffect(Unit) { viewModel.loadStats() }
    AdminDashboardContent(
        state = state,
        onMenuClick = onMenuClick,
        onOpenProfile = onOpenProfile,
        onRetry = viewModel::loadStats
    )
}

@Composable
private fun AdminDashboardContent(
    state: AdminDashboardUiState,
    onMenuClick: (AdminMenu) -> Unit,
    onOpenProfile: () -> Unit,
    onRetry: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiauMateLogo(iconSize = 32.dp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onOpenProfile) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                state.adminName.firstOrNull()?.uppercase() ?: "A",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
            item(key = "banner") { AdminBanner(state.adminName) }
            item(key = "stats") { StatsSection(state.stats, onRetry) }
            item(key = "menu-title") {
                Text("Menu admin", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            }
            items(AdminMenu.entries, key = { it.name }) { menu ->
                AdminMenuCard(
                    menu = menu,
                    badge = (state.stats as? UiState.Success)?.data?.let { stats ->
                        if (menu == AdminMenu.REQUESTS && stats.pendingRequests > 0) "${stats.pendingRequests} menunggu" else null
                    },
                    onClick = { onMenuClick(menu) }
                )
            }
        }
    }
}

@Composable
private fun AdminBanner(name: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Halo, ${name.ifBlank { "Admin" }}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Kelola data adopsi dan edukasi MiauMate dari sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                Icons.Outlined.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

@Composable
private fun StatsSection(stats: UiState<AdminStats>, onRetry: () -> Unit) {
    when (stats) {
        UiState.Loading, UiState.Empty -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(4) { StatTile("…", "", Modifier.weight(1f)) }
        }
        is UiState.Error -> Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stats.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRetry) { Text("Coba lagi") }
            }
        }
        is UiState.Success -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stats.data.pets.toString(), "Hewan", Modifier.weight(1f))
            StatTile(stats.data.pendingRequests.toString(), "Menunggu", Modifier.weight(1f))
            StatTile(stats.data.articles.toString(), "Artikel", Modifier.weight(1f))
            StatTile(stats.data.users.toString(), "Pengguna", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminMenuCard(menu: AdminMenu, badge: String?, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(menu.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(menu.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    menu.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (badge != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AdminDashboardPreview() {
    MiauMateTheme {
        AdminDashboardContent(
            state = AdminDashboardUiState(adminName = "Admin MiauMate", stats = UiState.Success(AdminStats(24, 3, 12, 58))),
            onMenuClick = {}, onOpenProfile = {}, onRetry = {}
        )
    }
}

