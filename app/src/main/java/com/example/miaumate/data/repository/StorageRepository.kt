package com.example.miaumate.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

/** Foto yang sudah terunggah ke Supabase Storage. */
data class UploadedImage(val bucket: String, val path: String, val publicUrl: String)

/** Upload foto ke Supabase Storage. Dipakai bersama oleh fitur pets dan care. */
interface StorageRepository {
    /**
     * Unggah foto dari [uri] (hasil Photo Picker) ke [bucket] pada folder `<userId>/`
     * dengan nama file unik, lalu kembalikan URL publiknya.
     */
    suspend fun uploadImage(bucket: String, userId: String, uri: Uri): Result<UploadedImage>

    /** Hapus foto (dipakai untuk membersihkan file bila penyimpanan ke database gagal). */
    suspend fun deleteImage(image: UploadedImage): Result<Unit>

    /**
     * Hapus foto berdasarkan public URL-nya (mis. saat hewan/artikel dihapus atau fotonya diganti).
     * URL dari luar bucket diabaikan.
     */
    suspend fun deleteImageByUrl(bucket: String, publicUrl: String?): Result<Unit>
}

class StorageRepositoryImpl(
    private val appContext: Context,
    private val supabase: SupabaseClient
) : StorageRepository {

    override suspend fun uploadImage(bucket: String, userId: String, uri: Uri): Result<UploadedImage> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = readAndCompress(uri)
                val path = "$userId/${System.currentTimeMillis()}-${UUID.randomUUID()}.jpg"
                val storageBucket = supabase.storage.from(bucket)
                storageBucket.upload(path, bytes) {
                    upsert = false
                    contentType = ContentType.Image.JPEG
                }
                UploadedImage(bucket = bucket, path = path, publicUrl = storageBucket.publicUrl(path))
            }
        }

    override suspend fun deleteImage(image: UploadedImage): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { supabase.storage.from(image.bucket).delete(image.path) }
    }

    override suspend fun deleteImageByUrl(bucket: String, publicUrl: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val marker = "/object/public/$bucket/"
                val path = publicUrl?.substringAfter(marker, missingDelimiterValue = "")
                    ?.substringBefore('?')
                    .orEmpty()
                if (path.isNotBlank()) supabase.storage.from(bucket).delete(path)
            }
        }

    /** Baca foto, perkecil sisi terpanjang menjadi maksimal [MAX_DIMENSION] px, lalu kompres ke JPEG. */
    private fun readAndCompress(uri: Uri): ByteArray {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: error("Foto tidak dapat dibaca")

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_DIMENSION) {
            sampleSize *= 2
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        } ?: error("Foto tidak dapat dibaca")

        val scale = MAX_DIMENSION.toFloat() / maxOf(decoded.width, decoded.height)
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
                .also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private companion object {
        const val MAX_DIMENSION = 1280
        const val JPEG_QUALITY = 85
    }
}
