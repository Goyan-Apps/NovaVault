package com.novavault.wallet.core.network.di

import android.content.Context
import android.content.pm.ApplicationInfo
import com.novavault.wallet.core.common.di.ApplicationScope
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveEndpoint
import com.novavault.wallet.core.network.api.MarketsApi
import com.novavault.wallet.core.network.api.TronApi
import com.novavault.wallet.core.network.endpoint.EndpointInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(@ApplicationContext context: Context): OkHttpClient {
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
        if (debuggable) {
            // BASIC level only: method + URL + status. Request/response bodies are
            // never logged, and this app never transmits secrets in requests anyway.
            val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideTronApi(
        okHttpClient: OkHttpClient,
        json: Json,
        preferencesRepository: UserPreferencesRepository,
        @ApplicationScope scope: CoroutineScope,
    ): TronApi {
        val currentEndpoint = AtomicReference(initialEndpoint(preferencesRepository))
        scope.launch {
            preferencesRepository.preferences.collect { prefs ->
                currentEndpoint.set(prefs.resolveEndpoint().baseUrl + "/")
            }
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(currentEndpoint.get())
            .client(
                okHttpClient.newBuilder()
                    .addInterceptor(EndpointInterceptor { currentEndpoint.get() })
                    .build(),
            )
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return retrofit.create(TronApi::class.java)
    }

    @Provides
    @Singleton
    fun provideMarketsApi(okHttpClient: OkHttpClient, json: Json): MarketsApi =
        Retrofit.Builder()
            .baseUrl("https://api.coingecko.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MarketsApi::class.java)

    private fun initialEndpoint(preferencesRepository: UserPreferencesRepository): String =
        runCatching { runBlocking { preferencesRepository.preferences.first().resolveEndpoint().baseUrl + "/" } }
            .getOrDefault("https://nile.trongrid.io/")
}
