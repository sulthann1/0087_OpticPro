package com.opticpro.app.ui.pesanan

import com.opticpro.app.data.remote.HargaLensaDto

val STATUS_FILTERS = listOf("Menunggu Konfirmasi", "Diproses", "Siap Diambil", "Selesai", "Dibatalkan")
val STATUS_STEPS = listOf("Menunggu Konfirmasi", "Diproses", "Siap Diambil", "Selesai")
val PEMBAYARAN_OPTIONS = listOf("Belum Bayar", "DP", "Lunas")
val JENIS_BUTUH_ADD = setOf("Bifocal", "Progresif")

// Status berikutnya pada alur normal (dijalankan Admin); null bila sudah di ujung alur
fun nextStatus(current: String): String? = when (current) {
    "Menunggu Konfirmasi" -> "Diproses"
    "Diproses" -> "Siap Diambil"
    "Siap Diambil" -> "Selesai"
    else -> null
}

fun nextStatusLabel(current: String): String? = when (current) {
    "Menunggu Konfirmasi" -> "Konfirmasi dan proses"
    "Diproses" -> "Tandai siap diambil"
    "Siap Diambil" -> "Tandai selesai"
    else -> null
}

fun adminCanCancel(status: String) = status == "Menunggu Konfirmasi" || status == "Diproses"
fun customerCanModify(status: String) = status == "Menunggu Konfirmasi"
fun canDelete(status: String) = status == "Menunggu Konfirmasi" || status == "Dibatalkan"

// Perkiraan total = harga frame + harga jenis lensa + tambahan coating; null bila ada data yang belum lengkap
fun hitungPerkiraan(hargaFrame: Int?, jenisLensa: String, coating: String, harga: HargaLensaDto?): Int? {
    val lensa = harga?.jenisLensa?.get(jenisLensa) ?: return null
    val tambahan = harga.coating[coating] ?: return null
    return (hargaFrame ?: return null) + lensa + tambahan
}