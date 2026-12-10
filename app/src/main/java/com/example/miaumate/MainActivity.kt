package com.example.miaumate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miaumate.core.navigation.AppNavGraph
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.feature.auth.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiauMateTheme {
                // AuthViewModel di-scope ke Activity: satu sumber status session untuk seluruh aplikasi.
                val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)
                AppNavGraph(authViewModel = authViewModel)
            }
        }
    }
}
