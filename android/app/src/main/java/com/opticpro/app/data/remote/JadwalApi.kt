package com.opticpro.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface JadwalApi {
    @GET("jadwal/slots")
    suspend fun slots(@Query("tanggal") tanggal: String): ApiResponse<List<SlotDto>>

    @GET("jadwal")
    suspend fun list(
        @Query("q") q: String?,
        @Query("status") status: String?,
        @Query("tanggal") tanggal: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<PagedResult<JadwalDto>>

    @GET("jadwal/{id}")
    suspend fun get(@Path("id") id: Int): ApiResponse<JadwalDto>

    @POST("jadwal")
    suspend fun create(@Body body: JadwalRequest): ApiResponse<JadwalDto>

    @PUT("jadwal/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: JadwalRequest): ApiResponse<JadwalDto>

    @PATCH("jadwal/{id}/status")
    suspend fun updateStatus(@Path("id") id: Int, @Body body: JadwalStatusRequest): ApiResponse<JadwalDto>

    @DELETE("jadwal/{id}")
    suspend fun delete(@Path("id") id: Int): ApiResponse<Unit>
}