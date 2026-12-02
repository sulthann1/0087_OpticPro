package com.opticpro.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ResepApi {
    @GET("resep")
    suspend fun list(@Query("q") q: String?, @Query("page") page: Int, @Query("limit") limit: Int = 20): ApiResponse<PagedResult<ResepDto>>

    @GET("resep/{id}")
    suspend fun get(@Path("id") id: Int): ApiResponse<ResepDto>

    @POST("resep")
    suspend fun create(@Body body: ResepRequest): ApiResponse<ResepDto>

    @PUT("resep/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: ResepRequest): ApiResponse<ResepDto>

    @PATCH("resep/{id}/verifikasi")
    suspend fun verify(@Path("id") id: Int): ApiResponse<ResepDto>

    @DELETE("resep/{id}")
    suspend fun delete(@Path("id") id: Int): ApiResponse<Unit>

    @GET("customers")
    suspend fun customers(@Query("q") q: String?): ApiResponse<List<CustomerDto>>
}