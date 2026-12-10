package com.example.miaumate.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.CatIllustration
import com.example.miaumate.core.components.DogIllustration
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.MiauMateLogo
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatDate
import com.example.miaumate.core.util.formatDateTime
import com.example.miaumate.feature.auth.AuthUser

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileContent(state = state, onLogout = viewModel::logout)
}

@Composable
private fun ProfileContent(state: ProfileUiState, onLogout: () -> Unit) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text("Profil", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(20.dp))

            // Kartu identitas pengguna
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            state.displayName.firstOrNull()?.uppercase() ?: "M",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.displayName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            state.user?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.roleLabel != null) {
                            Spacer(Modifier.height(6.dp))
                            InfoChip("Role: ${state.roleLabel}")
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))

            Text("Informasi akun", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            AccountInfoCard(state.user)
            Spacer(Modifier.height(24.dp))

            Text("Tentang aplikasi", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            AppIdentityCard(appVersion = state.appVersion)
            Spacer(Modifier.height(28.dp))

            if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage)
                Spacer(Modifier.height(12.dp))
            }
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                enabled = !state.isLoggingOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                if (state.isLoggingOut) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.error)
                } else {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
            title = { Text("Keluar dari MiauMate?") },
            text = { Text("Anda perlu masuk kembali dengan email dan password untuk menggunakan aplikasi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) { Text("Keluar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun AccountInfoCard(user: AuthUser?) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            InfoItem(Icons.Outlined.Email, "Email", user?.email.orEmpty().ifBlank { "-" })
            Divider()
            InfoItem(
                Icons.Outlined.VerifiedUser,
                "Status email",
                if (user?.isEmailConfirmed == true) "Terverifikasi" else "Belum terverifikasi"
            )
            Divider()
            InfoItem(Icons.Outlined.CalendarMonth, "Bergabung sejak", formatDate(user?.createdAt))
            Divider()
            InfoItem(Icons.Outlined.History, "Terakhir masuk", formatDateTime(user?.lastSignInAt))
            Divider()
            InfoItem(Icons.Outlined.Fingerprint, "ID pengguna", user?.id ?: "-", singleLine = true)
        }
    }
}

@Composable
private fun AppIdentityCard(appVersion: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                CatIllustration(Modifier.size(64.dp))
                DogIllustration(Modifier.size(70.dp))
            }
            MiauMateLogo()
            Text(
                "Aplikasi adopsi hewan dan edukasi perawatan hewan peliharaan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(6.dp))
                Text("Versi $appVersion", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun InfoItem(icon: ImageVector, label: String, value: String, singleLine: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun ProfilePreview() {
    MiauMateTheme {
        ProfileContent(
            state = ProfileUiState(
                user = AuthUser("1234-abcd", "budi@email.com", "2026-12-01T08:00:00+00:00", "2026-12-10T08:00:00+00:00", true),
                profile = UserProfile(id = "1234-abcd", fullName = "Budi Santoso", role = UserRole.MEMBER),
                displayName = "Budi Santoso",
                appVersion = "1.0"
            ),
            onLogout = {}
        )
    }
}
