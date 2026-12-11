package com.opticpro.app.data.repository

import com.opticpro.app.data.remote.FrameApi
import com.opticpro.app.data.remote.FrameDto
import com.opticpro.app.data.remote.PagedResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

data class FrameInput(
    val merk: String,
    val namaModel: String,
    val bahan: String,
    val jenisBingkai: String,
    val warna: String,
    val harga: String,
    val stok: String,
    val deskripsi: String,
)

@Singleton
class FrameRepository @Inject constructor(private val api: FrameApi, private val caller: ApiCaller) {

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    // Dipancarkan setiap data frame berubah, agar daftar dan detail memuat ulang
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    suspend fun list(q: String, page: Int): ApiResult<PagedResult<FrameDto>> =
        caller.call { api.list(q.trim().ifEmpty { null }, page).data ?: error("Respons kosong") }

    suspend fun get(id: Int): ApiResult<FrameDto> =
        caller.call { api.get(id).data ?: error("Respons kosong") }

    // id null = tambah, selain itu = ubah. Satu request multipart berisi semua field dan foto (opsional)
    suspend fun save(id: Int?, input: FrameInput, foto: ByteArray?): ApiResult<FrameDto> {
        val result = caller.call {
            val part = foto?.let {
                MultipartBody.Part.createFormData("foto", "foto.jpg", it.toRequestBody("image/jpeg".toMediaType()))
            }
            val fields = input.toParts()
            val res = if (id == null) api.create(fields, part) else api.update(id, fields, part)
            res.data ?: error("Respons kosong")
        }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }

    suspend fun delete(id: Int): ApiResult<Unit> {
        val result = caller.call {
            api.delete(id)
            Unit
        }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }
    // Memuat sampai 100 frame sekaligus untuk dipilih pada form pesanan
    suspend fun listAll(): ApiResult<PagedResult<FrameDto>> =
        caller.call { api.list(null, 1, 100).data ?: error("Respons kosong") }

    // Dipanggil repository lain setelah stok frame berubah (pesanan dibuat, diubah, dibatalkan, dihapus)
    fun notifyChanged() {
        _changes.tryEmit(Unit)
    }

}

private fun FrameInput.toParts(): Map<String, RequestBody> = mapOf(
    "merk" to merk,
    "nama_model" to namaModel,
    "bahan" to bahan,
    "jenis_bingkai" to jenisBingkai,
    "warna" to warna,
    "harga" to harga,
    "stok" to stok,
    "deskripsi" to deskripsi,
).mapValues { it.value.trim().toRequestBody("text/plain".toMediaType()) }