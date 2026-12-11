package com.opticpro.app.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale.forLanguageTag("id-ID")

// 1450000 -> "Rp 1.450.000"
fun formatRupiah(value: Int): String = "Rp " + String.format(ID, "%,d", value)

// -2.25 -> "-2,25"; 1.5 -> "+1,50"; 0 -> "0,00"
fun formatUkuran(value: Double): String = if (value == 0.0) "0,00" else String.format(ID, "%+.2f", value)

// "2026-11-10" -> "10 November 2026"
fun formatTanggal(iso: String): String = try {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMMM yyyy", ID))
} catch (e: Exception) {
    iso
}

// "2026-12-06T20:00:00.000Z" -> "7 Desember 2026" (waktu Jakarta)
fun formatTanggalIso(timestamp: String): String = try {
    Instant.parse(timestamp).atZone(ZoneId.of("Asia/Jakarta")).toLocalDate()
        .format(DateTimeFormatter.ofPattern("d MMMM yyyy", ID))
} catch (e: Exception) {
    timestamp
}

fun todayIso(): String = LocalDate.now().toString()