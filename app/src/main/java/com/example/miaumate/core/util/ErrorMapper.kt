package com.example.miaumate.core.util

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import java.io.IOException

/** Error yang dilempar repository ketika user mengajukan adopsi dua kali untuk hewan yang sama. */
class DuplicateRequestException : Exception("Anda sudah pernah mengajukan adopsi untuk hewan ini.")

/** Error ketika aksi membutuhkan login tetapi session tidak ada. */
class NotAuthenticatedException : Exception("Sesi Anda telah berakhir. Silakan masuk kembali.")

/** Baris profile user tidak ada (migration rbac.sql belum dijalankan atau trigger gagal). */
class ProfileNotFoundException : Exception(
    "Profil akun tidak ditemukan. Pastikan migration supabase/rbac.sql sudah dijalankan."
)

/**
 * Update/delete tidak mengenai baris apa pun. Dengan RLS, ini berarti user tidak berhak
 * atas data tersebut, atau datanya sudah dihapus.
 */
class AccessDeniedException : Exception(
    "Anda tidak memiliki akses untuk aksi ini, atau data sudah tidak ada."
)

/** Gabungan teks error dari exception Supabase untuk dicocokkan. */
private fun Throwable.errorText(): String = buildString {
    append(message.orEmpty())
    (this@errorText as? RestException)?.let {
        append(' ').append(it.error)
        append(' ').append(it.description.orEmpty())
    }
    (this@errorText as? PostgrestRestException)?.let { append(' ').append(it.code.orEmpty()) }
}

/** true jika error berasal dari pelanggaran unique constraint Postgres (kode 23505). */
fun Throwable.isUniqueViolation(): Boolean {
    val text = errorText()
    return "23505" in text || "duplicate key" in text
}

/** Ubah exception menjadi pesan berbahasa Indonesia yang aman ditampilkan ke user. */
fun Throwable.toUserMessage(): String {
    if (this is DuplicateRequestException || this is NotAuthenticatedException ||
        this is ProfileNotFoundException || this is AccessDeniedException
    ) {
        return message.orEmpty()
    }
    if (this is HttpRequestException || this is IOException || cause is IOException) {
        return "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
    }
    val text = errorText().lowercase()
    return when {
        "invalid login credentials" in text || "invalid_credentials" in text ->
            "Email atau password salah."
        "email not confirmed" in text || "email_not_confirmed" in text ->
            "Email belum dikonfirmasi. Buka tautan konfirmasi yang kami kirim ke email Anda."
        "user already registered" in text || "user_already_exists" in text ->
            "Email sudah terdaftar. Silakan masuk."
        "password should be" in text || "weak_password" in text ->
            "Password terlalu lemah. Gunakan minimal 8 karakter."
        "rate limit" in text || "over_email_send_rate_limit" in text ->
            "Terlalu banyak percobaan. Coba lagi beberapa saat lagi."
        "signup" in text && "disabled" in text ->
            "Pendaftaran akun sedang dinonaktifkan."
        "jwt" in text && "expired" in text ->
            "Sesi Anda telah berakhir. Silakan masuk kembali."
        isUniqueViolation() ->
            "Data yang sama sudah ada."
        "permission denied" in text || "row-level security" in text || "42501" in text ->
            "Akses ditolak server. Pastikan skema Supabase (supabase/schema.sql) sudah dijalankan."
        "bucket not found" in text ->
            "Penyimpanan foto belum disiapkan di Supabase."
        "payload too large" in text || "exceeded the maximum" in text ->
            "Ukuran foto terlalu besar (maksimal 5 MB)."
        "could not find the table" in text || "pgrst205" in text ->
            "Tabel database belum tersedia. Jalankan migration di folder supabase/."
        "role tidak dapat diubah" in text ->
            "Role tidak dapat diubah dari aplikasi."
        else -> "Terjadi kesalahan. Silakan coba lagi."
    }
}
