package com.opticpro.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ResepDto(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("diperiksa_oleh") val diperiksaOleh: Int? = null,
    @SerialName("tanggal_periksa") val tanggalPeriksa: String,
    @SerialName("od_sph") val odSph: Double,
    @SerialName("od_cyl") val odCyl: Double,
    @SerialName("od_axis") val odAxis: Int? = null,
    @SerialName("os_sph") val osSph: Double,
    @SerialName("os_cyl") val osCyl: Double,
    @SerialName("os_axis") val osAxis: Int? = null,
    @SerialName("add_value") val addValue: Double? = null,
    val pd: Int,
    val catatan: String? = null,
    @SerialName("status_verifikasi") val statusVerifikasi: String,
    @SerialName("nama_pelanggan") val namaPelanggan: String,
    @SerialName("nama_pemeriksa") val namaPemeriksa: String? = null,
) {
    val terverifikasi: Boolean get() = statusVerifikasi == "Terverifikasi"
}

// Nilai null tidak dikirim (explicitNulls = false); backend yang menolak dengan pesan per field
@Serializable
data class ResepRequest(
    @SerialName("user_id") val userId: Int? = null,
    @SerialName("tanggal_periksa") val tanggalPeriksa: String,
    @SerialName("od_sph") val odSph: Double?,
    @SerialName("od_cyl") val odCyl: Double?,
    @SerialName("od_axis") val odAxis: Int?,
    @SerialName("os_sph") val osSph: Double?,
    @SerialName("os_cyl") val osCyl: Double?,
    @SerialName("os_axis") val osAxis: Int?,
    @SerialName("add_value") val addValue: Double?,
    val pd: Int?,
    val catatan: String?,
)

@Serializable
data class CustomerDto(
    val id: Int,
    @SerialName("nama_lengkap") val namaLengkap: String,
    val email: String,
)