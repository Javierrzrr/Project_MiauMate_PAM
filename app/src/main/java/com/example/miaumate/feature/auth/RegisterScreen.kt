package com.example.miaumate.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miaumate.core.components.ErrorBanner
import com.example.miaumate.core.components.FormTextField
import com.example.miaumate.core.components.PrimaryButton
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.Validators

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.registerState.collectAsStateWithLifecycle()
    val backToLogin = {
        viewModel.finishRegistration()
        onNavigateToLogin()
    }
    BackHandler(onBack = backToLogin)
    RegisterContent(
        state = state,
        onFullNameChange = viewModel::onRegisterFullNameChange,
        onEmailChange = viewModel::onRegisterEmailChange,
        onPasswordChange = viewModel::onRegisterPasswordChange,
        onConfirmPasswordChange = viewModel::onRegisterConfirmPasswordChange,
        onRegister = viewModel::register,
        onNavigateToLogin = backToLogin
    )
}

@Composable
private fun RegisterContent(
    state: RegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onRegister: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            AuthHeader(
                title = "Buat akun baru",
                subtitle = "Gabung bersama MiauMate untuk mengadopsi dan merawat hewan."
            )
            Spacer(Modifier.height(28.dp))

            if (state.confirmationSentTo != null) {
                ConfirmationSentCard(email = state.confirmationSentTo, onNavigateToLogin = onNavigateToLogin)
                return@Column
            }

            if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage)
                Spacer(Modifier.height(16.dp))
            }

            FormTextField(
                value = state.fullName,
                onValueChange = onFullNameChange,
                label = "Nama lengkap",
                error = state.fullNameError,
                enabled = !state.isLoading,
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            Spacer(Modifier.height(8.dp))
            FormTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = "Email",
                placeholder = "nama@email.com",
                error = state.emailError,
                enabled = !state.isLoading,
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            Spacer(Modifier.height(8.dp))
            FormTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = "Password",
                error = state.passwordError,
                supportingText = "Minimal ${Validators.MIN_PASSWORD_LENGTH} karakter, berisi huruf dan angka",
                enabled = !state.isLoading,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                trailingIcon = { PasswordToggle(passwordVisible) { passwordVisible = !passwordVisible } },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
            )
            Spacer(Modifier.height(8.dp))
            FormTextField(
                value = state.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = "Konfirmasi password",
                error = state.confirmPasswordError,
                enabled = !state.isLoading,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = "Daftar",
                isLoading = state.isLoading,
                onClick = {
                    focusManager.clearFocus()
                    onRegister()
                }
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sudah punya akun?", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onNavigateToLogin, enabled = !state.isLoading) {
                    Text("Masuk")
                }
            }
        }
    }
}

/** Ditampilkan bila Supabase mewajibkan konfirmasi email sebelum login. */
@Composable
private fun ConfirmationSentCard(email: String, onNavigateToLogin: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.MarkEmailRead,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Text("Cek email Anda", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Kami telah mengirim tautan konfirmasi ke $email. " +
                    "Buka tautan tersebut, lalu kembali ke MiauMate untuk masuk.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tidak menerima email? Periksa folder spam.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            PrimaryButton(text = "Ke halaman Masuk", onClick = onNavigateToLogin)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterPreview() {
    MiauMateTheme {
        RegisterContent(
            state = RegisterUiState(email = "budi@email.com", confirmPasswordError = "Konfirmasi password tidak sama"),
            onFullNameChange = {}, onEmailChange = {}, onPasswordChange = {}, onConfirmPasswordChange = {}, onRegister = {}, onNavigateToLogin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterConfirmationPreview() {
    MiauMateTheme {
        RegisterContent(
            state = RegisterUiState(confirmationSentTo = "budi@email.com"),
            onFullNameChange = {}, onEmailChange = {}, onPasswordChange = {}, onConfirmPasswordChange = {}, onRegister = {}, onNavigateToLogin = {}
        )
    }
}
