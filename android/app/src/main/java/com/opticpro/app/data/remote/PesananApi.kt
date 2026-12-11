package com.opticpro.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PesananApi {
    @GET("pesanan")
    suspend fun list(
        @Query("q") q: String?,
        @Query("status") status: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<PagedResult<PesananDto>>

    @GET("pesanan/{id}")
    suspend fun get(@Path("id") id: Int): ApiResponse<PesananDto>

    @GET("pesanan/harga-lensa")
    suspend fun hargaLensa(): ApiResponse<HargaLensaDto>

    @POST("pesanan")
    suspend fun create(@Body body: PesananRequest): ApiResponse<PesananDto>

    @PUT("pesanan/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: PesananRequest): ApiResponse<PesananDto>

    @PATCH("pesanan/{id}/status")
    suspend fun updateStatus(@Path("id") id: Int, @Body body: StatusRequest): ApiResponse<PesananDto>

    @PATCH("pesanan/{id}/pembayaran")
    suspend fun updatePembayaran(@Path("id") id: Int, @Body body: PembayaranRequest): ApiResponse<PesananDto>

    @DELETE("pesanan/{id}")
    suspend fun delete(@Path("id") id: Int): ApiResponse<Unit>
}