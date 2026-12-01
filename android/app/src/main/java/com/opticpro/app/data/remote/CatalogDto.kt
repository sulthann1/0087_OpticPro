package com.opticpro.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Respons daftar dari backend: {items, page, limit, total}
@Serializable
data class PagedResult<T>(val items: List<T>, val page: Int, val limit: Int, val total: Int)

@Serializable
data class FrameDto(
    val id: Int,
    val merk: String,
    @SerialName("nama_model") val namaModel: String,
    val bahan: String,
    @SerialName("jenis_bingkai") val jenisBingkai: String,
    val warna: String,
    val harga: Int,
    val stok: Int,
    @SerialName("gambar_url") val gambarUrl: String? = null,
    val deskripsi: String? = null,
)