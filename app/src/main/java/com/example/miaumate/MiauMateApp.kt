package com.example.miaumate

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade

/**
 * Application MiauMate.
 * - Memegang [AppContainer] (repository untuk semua ViewModel).
 * - Menyediakan ImageLoader Coil global yang memuat gambar (mis. dari Supabase Storage) lewat Ktor.
 */
class MiauMateApp : Application(), SingletonImageLoader.Factory {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}

/** Ambil [MiauMateApp] dari [CreationExtras] di dalam ViewModel factory. */
fun CreationExtras.miauMateApp(): MiauMateApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MiauMateApp
