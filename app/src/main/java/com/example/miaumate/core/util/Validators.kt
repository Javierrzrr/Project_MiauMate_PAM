package com.example.miaumate.core.util

/** Validasi form. Mengembalikan pesan error, atau null bila valid. */
object Validators {

    private val EmailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PhoneRegex = Regex("^(\\+62|62|0)8[0-9]{7,12}$")

    const val MIN_PASSWORD_LENGTH = 8

    fun email(value: String): String? = when {
        value.isBlank() -> "Email wajib diisi"
        !EmailRegex.matches(value.trim()) -> "Format email tidak valid"
        else -> null
    }

    fun password(value: String): String? = when {
        value.isEmpty() -> "Password wajib diisi"
        value.length < MIN_PASSWORD_LENGTH -> "Password minimal $MIN_PASSWORD_LENGTH karakter"
        value.none { it.isLetter() } || value.none { it.isDigit() } -> "Password harus berisi huruf dan angka"
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Konfirmasi password wajib diisi"
        confirm != password -> "Konfirmasi password tidak sama"
        else -> null
    }

    fun required(value: String, label: String, minLength: Int = 1, maxLength: Int = 2000): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> "$label wajib diisi"
            trimmed.length < minLength -> "$label minimal $minLength karakter"
            trimmed.length > maxLength -> "$label maksimal $maxLength karakter"
            else -> null
        }
    }

    fun phone(value: String): String? {
        val normalized = value.replace(" ", "").replace("-", "")
        return when {
            normalized.isEmpty() -> "Nomor kontak wajib diisi"
            !PhoneRegex.matches(normalized) -> "Gunakan nomor HP Indonesia, mis. 081234567890"
            else -> null
        }
    }

    /** Umur dalam bulan, 0–360. */
    fun ageMonths(value: String): String? {
        val number = value.trim().toIntOrNull()
        return when {
            value.isBlank() -> "Umur wajib diisi"
            number == null -> "Umur harus berupa angka"
            number < 0 || number > 360 -> "Umur harus antara 0 dan 360 bulan"
            else -> null
        }
    }
}
