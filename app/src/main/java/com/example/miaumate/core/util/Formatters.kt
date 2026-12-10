package com.example.miaumate.core.util

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private val DateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", IndonesianLocale)
private val DateTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", IndonesianLocale)

/** "2026-12-10T08:00:00+00:00" → "10 Des 2026". Mengembalikan "-" bila tidak bisa dibaca. */
fun formatDate(isoTimestamp: String?): String = format(isoTimestamp, DateFormatter)

/** "2026-12-10T08:00:00+00:00" → "10 Des 2026, 15:00" (zona waktu perangkat). */
fun formatDateTime(isoTimestamp: String?): String = format(isoTimestamp, DateTimeFormat)

private fun format(isoTimestamp: String?, formatter: DateTimeFormatter): String {
    if (isoTimestamp.isNullOrBlank()) return "-"
    return runCatching {
        OffsetDateTime.parse(isoTimestamp)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(formatter)
    }.getOrDefault("-")
}

/** Umur dalam bulan → "8 bulan", "1 tahun", "2 tahun 3 bulan". */
fun formatAgeMonths(months: Int): String {
    if (months < 12) return "$months bulan"
    val years = months / 12
    val rest = months % 12
    return if (rest == 0) "$years tahun" else "$years tahun $rest bulan"
}

/** Ambil nama sapaan dari email: "budi.santoso@mail.com" → "Budi". */
fun displayNameFromEmail(email: String?): String {
    val local = email?.substringBefore('@').orEmpty()
    val first = local.split('.', '_', '-', '+').firstOrNull { it.isNotBlank() } ?: return "Sahabat Hewan"
    val letters = first.filter { it.isLetter() }
    return letters.ifBlank { first }.replaceFirstChar { it.titlecase(IndonesianLocale) }
}
