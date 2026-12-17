package com.opticpro.app.di

import com.opticpro.app.BuildConfig
import com.opticpro.app.data.remote.AuthApi
import com.opticpro.app.data.remote.AuthInterceptor
import com.opticpro.app.data.remote.FrameApi
import com.opticpro.app.data.remote.ResepApi
import com.opticpro.app.data.remote.TokenAuthenticator
import com.opticpro.app.data.remote.PesananApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import com.opticpro.app.data.remote.JadwalApi

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Provides @Singleton
    fun providePesananApi(retrofit: Retrofit): PesananApi = retrofit.create(PesananApi::class.java)

    @Provides @Singleton
    fun provideOkHttp(auth: AuthInterceptor, authenticator: TokenAuthenticator): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(auth)
            .authenticator(authenticator)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactHeader("Authorization") // token tidak boleh muncul di log
                    })
                }
            }
            .build()

    @Provides @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides @Singleton
    fun provideFrameApi(retrofit: Retrofit): FrameApi = retrofit.create(FrameApi::class.java)

    @Provides @Singleton
    fun provideResepApi(retrofit: Retrofit): ResepApi = retrofit.create(ResepApi::class.java)

    @Provides @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides @Singleton
    fun provideJadwalApi(retrofit: Retrofit): JadwalApi = retrofit.create(JadwalApi::class.java)
}

