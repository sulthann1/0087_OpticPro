package com.opticpro.app.data.repository

import com.opticpro.app.data.remote.HargaLensaDto
import com.opticpro.app.data.remote.PagedResult
import com.opticpro.app.data.remote.PembayaranRequest
import com.opticpro.app.data.remote.PesananApi
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.remote.PesananRequest
import com.opticpro.app.data.remote.StatusRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PesananRepository @Inject constructor(
    private val api: PesananApi,
    private val frames: FrameRepository,
    private val caller: ApiCaller,
) {
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    // Setiap perubahan pesanan juga mengubah stok frame, jadi katalog ikut diberi tahu
    private fun changed() {
        _changes.tryEmit(Unit)
        frames.notifyChanged()
    }

    suspend fun list(q: String, status: String?, page: Int): ApiResult<PagedResult<PesananDto>> =
        caller.call { api.list(q.trim().ifEmpty { null }, status, page).data ?: error("Respons kosong") }

    suspend fun get(id: Int): ApiResult<PesananDto> =
        caller.call { api.get(id).data ?: error("Respons kosong") }

    suspend fun hargaLensa(): ApiResult<HargaLensaDto> =
        caller.call { api.hargaLensa().data ?: error("Respons kosong") }

    // id null = buat pesanan, selain itu = ubah pesanan
    suspend fun save(id: Int?, body: PesananRequest): ApiResult<PesananDto> {
        val result = caller.call {
            val res = if (id == null) api.create(body) else api.update(id, body)
            res.data ?: error("Respons kosong")
        }
        if (result is ApiResult.Success) changed()
        return result
    }

    suspend fun setStatus(id: Int, status: String): ApiResult<PesananDto> {
        val result = caller.call { api.updateStatus(id, StatusRequest(status)).data ?: error("Respons kosong") }
        if (result is ApiResult.Success) changed()
        return result
    }

    suspend fun setPembayaran(id: Int, status: String): ApiResult<PesananDto> {
        val result = caller.call { api.updatePembayaran(id, PembayaranRequest(status)).data ?: error("Respons kosong") }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }

    suspend fun delete(id: Int): ApiResult<Unit> {
        val result = caller.call {
            api.delete(id)
            Unit
        }
        if (result is ApiResult.Success) changed()
        return result
    }
}