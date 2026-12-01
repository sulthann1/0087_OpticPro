package com.opticpro.app.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

interface FrameApi {
    @GET("frames")
    suspend fun list(@Query("q") q: String?, @Query("page") page: Int, @Query("limit") limit: Int = 20): ApiResponse<PagedResult<FrameDto>>

    @GET("frames/{id}")
    suspend fun get(@Path("id") id: Int): ApiResponse<FrameDto>

    @Multipart
    @POST("frames")
    suspend fun create(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part foto: MultipartBody.Part?,
    ): ApiResponse<FrameDto>

    @Multipart
    @PUT("frames/{id}")
    suspend fun update(
        @Path("id") id: Int,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part foto: MultipartBody.Part?,
    ): ApiResponse<FrameDto>

    @DELETE("frames/{id}")
    suspend fun delete(@Path("id") id: Int): ApiResponse<Unit>
}