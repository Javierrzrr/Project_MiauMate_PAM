package com.example.miaumate.feature.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.components.EmptyContent
import com.example.miaumate.core.components.ErrorContent
import com.example.miaumate.core.components.FormTextField
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.LoadingContent
import com.example.miaumate.core.components.UiState
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatDate
import com.example.miaumate.feature.profile.UserProfile
import com.example.miaumate.feature.profile.UserRole

@Composable
fun AdminUsersScreen(
    onBack: () -> Unit,
    viewModel: AdminUsersViewModel = viewModel(factory = AdminUsersViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminUsersContent(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::loadUsers,
        onEdit = viewModel::startEdit,
        onEditNameChange = viewModel::onEditNameChange,
        onSave = viewModel::saveName,
        onCancelEdit = viewModel::cancelEdit,
        onMessageShown = viewModel::messageShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminUsersContent(
    state: AdminUsersUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: (UserProfile) -> Unit,
    onEditNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onMessageShown()
    }
    if (state.editingUser != null) {
        AlertDialog(
            onDismissRequest = onCancelEdit,
            title = { Text("Ubah nama pengguna") },
            text = {
                Column {
                    FormTextField(
                        value = state.editName,
                        onValueChange = onEditNameChange,
                        label = "Nama lengkap",
                        error = state.editNameError,
                        enabled = !state.isSaving,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                    )
                    Text(
                        "Role tidak dapat diubah dari aplikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onSave, enabled = !state.isSaving) {
                    Text(if (state.isSaving) "Menyimpan..." else "Simpan")
                }
            },
            dismissButton = { TextButton(onClick = onCancelEdit, enabled = !state.isSaving) { Text("Batal") } }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Kelola Pengguna") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (val users = state.users) {
                UiState.Loading -> LoadingContent()
                UiState.Empty -> EmptyContent(title = "Belum ada pengguna", message = "Pengguna yang mendaftar akan tampil di sini.")
                is UiState.Error -> ErrorContent(message = users.message, onRetry = onRefresh)
                is UiState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(users.data, key = { it.id }) { user ->
                            UserCard(user = user, onEdit = { onEdit(user) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserCard(user: UserProfile, onEdit: () -> Unit) {
    val name = user.fullName?.takeIf { it.isNotBlank() } ?: "Tanpa nama"
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (user.isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name.first().uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (user.isAdmin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Bergabung ${formatDate(user.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            InfoChip(UserRole.label(user.role), emphasized = user.isAdmin)
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Ubah nama $name")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AdminUsersPreview() {
    MiauMateTheme {
        AdminUsersContent(
            state = AdminUsersUiState(
                users = UiState.Success(
                    listOf(
                        UserProfile("1", "Admin MiauMate", UserRole.ADMIN, "2026-12-01T08:00:00+00:00"),
                        UserProfile("2", "Budi Santoso", UserRole.MEMBER, "2026-12-05T08:00:00+00:00")
                    )
                )
            ),
            onBack = {}, onRefresh = {}, onEdit = {}, onEditNameChange = {}, onSave = {},
            onCancelEdit = {}, onMessageShown = {}
        )
    }
}
