package com.mehfil.app.di

import android.content.Context
import androidx.room.Room
import com.mehfil.app.BuildConfig
import com.mehfil.app.data.local.MehfilDatabase
import com.mehfil.app.data.local.SessionStore
import com.mehfil.app.data.remote.MehfilApi
import dagger.hilt.android.qualifiers.ApplicationContext
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun moshi(): Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    @Provides
    @Singleton
    fun okHttp(sessionStore: SessionStore): OkHttpClient {
        val auth = Interceptor { chain ->
            val token = runBlocking { sessionStore.token.first() }
            val apiUrl = runBlocking { sessionStore.apiUrl.first() }
            val target = (com.mehfil.app.data.local.ApiUrl.normalize(apiUrl).trimEnd('/') + "/").toHttpUrlOrNull()
            val original = chain.request()
            val rewritten = if (target == null) original else original.newBuilder()
                .url(
                    original.url.newBuilder()
                        .scheme(target.scheme)
                        .host(target.host)
                        .port(target.port)
                        .build(),
                )
                .build()
            val request = if (token.isNullOrBlank()) rewritten
            else rewritten.newBuilder().header("Authorization", "Bearer $token").build()
            chain.proceed(request)
        }
        return OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(auth)
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
    }

    @Provides
    @Singleton
    fun api(client: OkHttpClient, moshi: Moshi): MehfilApi =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MehfilApi::class.java)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): MehfilDatabase =
        Room.databaseBuilder(context, MehfilDatabase::class.java, "mehfil.db").build()
}
