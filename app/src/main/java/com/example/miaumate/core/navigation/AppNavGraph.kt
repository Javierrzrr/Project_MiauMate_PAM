package com.example.miaumate.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.example.miaumate.core.components.MiauMateLogo
import com.example.miaumate.core.components.PrimaryButton
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.feature.auth.AccessState
import com.example.miaumate.feature.auth.AuthViewModel
import com.example.miaumate.feature.auth.LoginScreen
import com.example.miaumate.feature.auth.RegisterScreen

/**
 * Pusat navigasi MiauMate, berbasis session + role.
 *
 * - session/role sedang dimuat → splash,
 * - tidak ada session → hanya graph Login/Register,
 * - login, role `admin` (dari tabel `profiles`) → Admin Dashboard,
 * - login, role `member` → Member Dashboard (bottom navigation),
 * - login tetapi role gagal dibaca → layar error dengan "Coba lagi" / "Keluar".
 *
 * NavHost dibuat ulang (key) setiap kali user atau role berubah, sehingga back stack lama
 * terhapus dan layar sebelumnya tidak bisa dibuka kembali dengan tombol Back setelah logout.
 */
@Composable
fun AppNavGraph(authViewModel: AuthViewModel) {
    val access by authViewModel.accessState.collectAsStateWithLifecycle()

    when (val current = access) {
        AccessState.Loading -> SplashContent()
        AccessState.Unauthenticated -> key("auth") {
            AuthNavHost(rememberNavController(), authViewModel)
        }
        is AccessState.Granted -> key(current.user.id, current.profile.role) {
            if (current.isAdmin) AdminNavGraph() else MemberDashboardScreen()
        }
        is AccessState.ProfileError -> ProfileErrorContent(
            message = current.message,
            onRetry = authViewModel::retryLoadProfile,
            onLogout = authViewModel::logout
        )
    }
}

@Composable
private fun AuthNavHost(navController: NavHostController, authViewModel: AuthViewModel) {
    NavHost(navController = navController, startDestination = AuthGraphRoute) {
        navigation<AuthGraphRoute>(startDestination = LoginRoute) {
            composable<LoginRoute> {
                LoginScreen(
                    viewModel = authViewModel,
                    onNavigateToRegister = {
                        authViewModel.clearRegisterForm()
                        navController.navigate(RegisterRoute) { launchSingleTop = true }
                    }
                )
            }
            composable<RegisterRoute> {
                RegisterScreen(
                    viewModel = authViewModel,
                    onNavigateToLogin = {
                        if (!navController.popBackStack(LoginRoute, inclusive = false)) {
                            navController.navigate(LoginRoute) { launchSingleTop = true }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SplashContent() {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MiauMateLogo(iconSize = 56.dp)
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}

/** Login berhasil tetapi role tidak bisa dibaca; akses tidak diberikan sampai role diketahui. */
@Composable
private fun ProfileErrorContent(message: String, onRetry: () -> Unit, onLogout: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MiauMateLogo(iconSize = 48.dp)
            Spacer(Modifier.height(24.dp))
            Text("Gagal memuat data akun", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(text = "Coba lagi", onClick = onRetry)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onLogout) { Text("Keluar") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileErrorPreview() {
    MiauMateTheme {
        ProfileErrorContent(
            message = "Profil akun tidak ditemukan. Pastikan migration supabase/rbac.sql sudah dijalankan.",
            onRetry = {},
            onLogout = {}
        )
    }
}
