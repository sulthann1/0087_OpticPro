package com.opticpro.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JadwalDto(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    val tanggal: String,
    val jam: String,
    val keluhan: String? = null,
    val status: String,
    @SerialName("catatan_admin") val catatanAdmin: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("nama_pelanggan") val namaPelanggan: String,
)

@Serializable
data class JadwalRequest(val tanggal: String, val jam: String, val keluhan: String? = null)

// catatan_admin wajib diisi backend saat Admin menolak atau membatalkan
@Serializable
data class JadwalStatusRequest(
    val status: String,
    @SerialName("catatan_admin") val catatanAdmin: String? = null,
)

// Satu slot jam pada tanggal tertentu dan apakah masih tersedia
@Serializable
data class SlotDto(val jam: String, val tersedia: Boolean)