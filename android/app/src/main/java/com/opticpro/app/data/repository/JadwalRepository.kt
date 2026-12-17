package com.opticpro.app.data.repository

import com.opticpro.app.data.remote.JadwalApi
import com.opticpro.app.data.remote.JadwalDto
import com.opticpro.app.data.remote.JadwalRequest
import com.opticpro.app.data.remote.JadwalStatusRequest
import com.opticpro.app.data.remote.PagedResult
import com.opticpro.app.data.remote.SlotDto
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JadwalRepository @Inject constructor(private val api: JadwalApi, private val caller: ApiCaller) {
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    suspend fun list(q: String, status: String?, page: Int): ApiResult<PagedResult<JadwalDto>> =
        caller.call { api.list(q.trim().ifEmpty { null }, status, null, page).data ?: error("Respons kosong") }

    suspend fun get(id: Int): ApiResult<JadwalDto> =
        caller.call { api.get(id).data ?: error("Respons kosong") }

    suspend fun slots(tanggal: String): ApiResult<List<SlotDto>> =
        caller.call { api.slots(tanggal).data.orEmpty() }

    // id null = buat jadwal, selain itu = ubah jadwal
    suspend fun save(id: Int?, body: JadwalRequest): ApiResult<JadwalDto> {
        val result = caller.call {
            val res = if (id == null) api.create(body) else api.update(id, body)
            res.data ?: error("Respons kosong")
        }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }

    suspend fun setStatus(id: Int, status: String, catatanAdmin: String? = null): ApiResult<JadwalDto> {
        val result = caller.call {
            api.updateStatus(id, JadwalStatusRequest(status, catatanAdmin)).data ?: error("Respons kosong")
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
}