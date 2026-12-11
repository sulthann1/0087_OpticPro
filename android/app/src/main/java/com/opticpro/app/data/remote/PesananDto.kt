package com.opticpro.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PesananDto(
    val id: Int,
    @SerialName("kode_pesanan") val kodePesanan: String,
    @SerialName("user_id") val userId: Int,
    @SerialName("resep_id") val resepId: Int,
    @SerialName("frame_id") val frameId: Int,
    @SerialName("jenis_lensa") val jenisLensa: String,
    val coating: String,
    @SerialName("harga_frame") val hargaFrame: Int,
    @SerialName("harga_lensa") val hargaLensa: Int,
    @SerialName("total_harga") val totalHarga: Int,
    @SerialName("status_pengerjaan") val statusPengerjaan: String,
    @SerialName("status_pembayaran") val statusPembayaran: String,
    val catatan: String? = null,
    @SerialName("tanggal_selesai") val tanggalSelesai: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("nama_pelanggan") val namaPelanggan: String,
    @SerialName("frame_merk") val frameMerk: String,
    @SerialName("frame_nama_model") val frameNamaModel: String,
    @SerialName("frame_gambar_url") val frameGambarUrl: String? = null,
    @SerialName("resep_tanggal") val resepTanggal: String,
    @SerialName("od_sph") val odSph: Double,
    @SerialName("od_cyl") val odCyl: Double,
    @SerialName("od_axis") val odAxis: Int? = null,
    @SerialName("os_sph") val osSph: Double,
    @SerialName("os_cyl") val osCyl: Double,
    @SerialName("os_axis") val osAxis: Int? = null,
    @SerialName("add_value") val addValue: Double? = null,
    val pd: Int,
)

@Serializable
data class PesananRequest(
    @SerialName("resep_id") val resepId: Int,
    @SerialName("frame_id") val frameId: Int,
    @SerialName("jenis_lensa") val jenisLensa: String,
    val coating: String,
    val catatan: String? = null,
)

@Serializable
data class StatusRequest(val status: String)

@Serializable
data class PembayaranRequest(@SerialName("status_pembayaran") val statusPembayaran: String)

// Daftar harga dari backend: nama jenis lensa atau coating -> harga (Rupiah)
@Serializable
data class HargaLensaDto(
    @SerialName("jenis_lensa") val jenisLensa: Map<String, Int>,
    val coating: Map<String, Int>,
)