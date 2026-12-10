package com.example.miaumate

import android.content.Context
import com.example.miaumate.core.supabase.SupabaseProvider
import com.example.miaumate.data.repository.StorageRepository
import com.example.miaumate.data.repository.StorageRepositoryImpl
import com.example.miaumate.feature.adoption.AdoptionRepository
import com.example.miaumate.feature.adoption.AdoptionRepositoryImpl
import com.example.miaumate.feature.auth.AuthRepository
import com.example.miaumate.feature.auth.AuthRepositoryImpl
import com.example.miaumate.feature.care.CareArticlesRepository
import com.example.miaumate.feature.care.CareArticlesRepositoryImpl
import com.example.miaumate.feature.pets.PetsRepository
import com.example.miaumate.feature.pets.PetsRepositoryImpl
import com.example.miaumate.feature.profile.ProfileRepository
import com.example.miaumate.feature.profile.ProfileRepositoryImpl

/**
 * Manual dependency injection: membuat satu instance setiap repository
 * di atas [SupabaseProvider.client]. Dipegang oleh [MiauMateApp].
 */
class AppContainer(appContext: Context) {

    private val supabase = SupabaseProvider.client

    val authRepository: AuthRepository by lazy { AuthRepositoryImpl(supabase) }

    val profileRepository: ProfileRepository by lazy { ProfileRepositoryImpl(supabase) }

    val storageRepository: StorageRepository by lazy { StorageRepositoryImpl(appContext, supabase) }

    val petsRepository: PetsRepository by lazy { PetsRepositoryImpl(supabase) }

    val adoptionRepository: AdoptionRepository by lazy { AdoptionRepositoryImpl(supabase) }

    val careArticlesRepository: CareArticlesRepository by lazy { CareArticlesRepositoryImpl(supabase) }
}
