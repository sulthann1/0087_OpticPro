package com.opticpro.app.data.repository

import com.opticpro.app.data.remote.CustomerDto
import com.opticpro.app.data.remote.PagedResult
import com.opticpro.app.data.remote.ResepApi
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.data.remote.ResepRequest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ResepInput(
    val userId: Int?,
    val tanggal: String,
    val odSph: String,
    val odCyl: String,
    val odAxis: String,
    val osSph: String,
    val osCyl: String,
    val osAxis: String,
    val addValue: String,
    val pd: String,
    val catatan: String,
)

@Singleton
class ResepRepository @Inject constructor(private val api: ResepApi, private val caller: ApiCaller) {

    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    suspend fun list(q: String, page: Int): ApiResult<PagedResult<ResepDto>> =
        caller.call { api.list(q.trim().ifEmpty { null }, page).data ?: error("Respons kosong") }

    suspend fun get(id: Int): ApiResult<ResepDto> =
        caller.call { api.get(id).data ?: error("Respons kosong") }

    suspend fun customers(q: String): ApiResult<List<CustomerDto>> =
        caller.call { api.customers(q.trim().ifEmpty { null }).data.orEmpty() }

    // id null = tambah, selain itu = ubah
    suspend fun save(id: Int?, input: ResepInput): ApiResult<ResepDto> {
        val body = input.toRequest()
        val result = caller.call {
            val res = if (id == null) api.create(body) else api.update(id, body)
            res.data ?: error("Respons kosong")
        }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }

    suspend fun verify(id: Int): ApiResult<ResepDto> {
        val result = caller.call { api.verify(id).data ?: error("Respons kosong") }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }

    // Resep milik pengguna yang sudah terverifikasi (satu-satunya yang boleh dipakai memesan)
    suspend fun listVerified(): ApiResult<List<ResepDto>> =
        caller.call { api.list(null, 1, 100).data?.items.orEmpty().filter { it.terverifikasi } }

    suspend fun delete(id: Int): ApiResult<Unit> {
        val result = caller.call {
            api.delete(id)
            Unit
        }
        if (result is ApiResult.Success) _changes.tryEmit(Unit)
        return result
    }
}

// Koma desimal diterima ("-2,25") dan diubah menjadi titik
private fun String.toDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()

private fun ResepInput.toRequest() = ResepRequest(
    userId = userId,
    tanggalPeriksa = tanggal.trim(),
    odSph = odSph.toDecimal(),
    odCyl = odCyl.toDecimal(),
    odAxis = odAxis.trim().toIntOrNull(),
    osSph = osSph.toDecimal(),
    osCyl = osCyl.toDecimal(),
    osAxis = osAxis.trim().toIntOrNull(),
    addValue = addValue.toDecimal(),
    pd = pd.trim().toIntOrNull(),
    catatan = catatan.trim().ifEmpty { null },
)