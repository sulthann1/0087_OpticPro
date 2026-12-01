package com.opticpro.app.data.repository

import com.opticpro.app.data.remote.ApiResponse
import com.opticpro.app.data.remote.ErrorData
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class ApiCaller @Inject constructor(private val json: Json) {
    suspend fun <T> call(block: suspend () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val body = try {
            e.response()?.errorBody()?.string()?.let { json.decodeFromString<ApiResponse<ErrorData>>(it) }
        } catch (_: Exception) {
            null
        }
        ApiResult.Failure(
            body?.message?.ifBlank { null } ?: "Terjadi kesalahan (${e.code()})",
            body?.data?.errors.orEmpty(),
        )
    } catch (e: IOException) {
        ApiResult.Failure("Tidak dapat terhubung ke server. Periksa koneksi internet Anda.")
    } catch (e: Exception) {
        ApiResult.Failure("Terjadi kesalahan tak terduga.")
    }
}