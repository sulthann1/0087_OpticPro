package com.opticpro.app.ui.jadwal

import java.time.LocalDate

val JADWAL_STATUS_FILTERS = listOf("Menunggu", "Dikonfirmasi", "Selesai", "Dibatalkan")

// Aksi status yang tersedia bagi Admin. needsReason = backend mewajibkan alasan (catatan_admin)
enum class JadwalAction(val label: String, val target: String, val needsReason: Boolean) {
    KONFIRMASI("Konfirmasi jadwal", "Dikonfirmasi", false),
    TOLAK("Tolak jadwal", "Dibatalkan", true),
    SELESAI("Tandai selesai", "Selesai", false),
    BATALKAN("Batalkan jadwal", "Dibatalkan", true),
}

fun adminActionsFor(status: String): List<JadwalAction> = when (status) {
    "Menunggu" -> listOf(JadwalAction.KONFIRMASI, JadwalAction.TOLAK)
    "Dikonfirmasi" -> listOf(JadwalAction.SELESAI, JadwalAction.BATALKAN)
    else -> emptyList()
}

// Customer hanya boleh mengubah dan membatalkan saat Menunggu (REQ-JDW-05)
fun jadwalCustomerCanModify(status: String) = status == "Menunggu"

fun jadwalCanDelete(status: String) = status == "Menunggu" || status == "Dibatalkan"

// Tanggal ISO yang benar-benar ada di kalender (menolak 2026-02-30)
fun isValidDate(s: String): Boolean = try {
    LocalDate.parse(s)
    true
} catch (e: Exception) {
    false
}

// Pilihan cepat di form: label dan tanggalnya (format YYYY-MM-DD)
fun quickDates(today: LocalDate): List<Pair<String, String>> = listOf(
    "Besok" to today.plusDays(1).toString(),
    "Lusa" to today.plusDays(2).toString(),
    "Minggu depan" to today.plusDays(7).toString(),
)