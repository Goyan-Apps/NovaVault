package com.novavault.wallet.core.network.di

import android.content.Context
import android.content.pm.ApplicationInfo
import com.novavault.wallet.core.common.di.ApplicationScope
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.network.api.MarketDataApi
import com.novavault.wallet.core.network.api.TronApi
import com.novavault.wallet.core.network.api.TronTokenCatalogApi
import com.novavault.wallet.core.network.endpoint.EndpointInterceptor
import com.novavault.wallet.core.network.endpoint.MainnetGuardInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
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

    /**
     * The active TRON network. Sits on an AtomicReference so the HTTP layer can
     * retarget mid-session when the user switches networks; every consumer sees
     * a consistent, current view.
     */
    @Provides
    @Singleton
    fun provideActiveNetworkRef(
        preferencesRepository: UserPreferencesRepository,
        @ApplicationScope scope: CoroutineScope,
    ): ActiveNetworkRef {
        val ref = ActiveNetworkRef(TronNetwork.NILE)
        scope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                ref.set(prefs.resolveNetwork())
            }
        }
        return ref
    }

    @Provides
    @Singleton
    fun provideTronApi(okHttpClient: OkHttpClient, json: Json, activeNetwork: ActiveNetworkRef): TronApi {
        val retrofit = Retrofit.Builder()
            .baseUrl(activeNetwork.current.baseUrl + "/")
            .client(
                okHttpClient.newBuilder()
                    .addInterceptor(EndpointInterceptor { activeNetwork.current.baseUrl })
                    .addInterceptor(MainnetGuardInterceptor { activeNetwork.current.isMainnet })
                    .build(),
            )
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return retrofit.create(TronApi::class.java)
    }

    @Provides
    @Singleton
    fun provideTronTokenCatalogApi(okHttpClient: OkHttpClient, json: Json): TronTokenCatalogApi =
        Retrofit.Builder()
            .baseUrl(TRONSCAN_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TronTokenCatalogApi::class.java)

    @Provides
    @Singleton
    fun provideMarketDataApi(okHttpClient: OkHttpClient, json: Json): MarketDataApi =
        Retrofit.Builder()
            .baseUrl("https://api.coingecko.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MarketDataApi::class.java)

    /** Blockstream Esplora REST API for Bitcoin mainnet (read-only, no key). */
    @Provides
    @Singleton
    fun provideEsploraApi(okHttpClient: OkHttpClient, json: Json): com.novavault.wallet.core.network.api.EsploraApi =
        Retrofit.Builder()
            .baseUrl("https://blockstream.info/api/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(com.novavault.wallet.core.network.api.EsploraApi::class.java)

    /** HTTPS-only Tronscan base URL (public TRC-20 token directory). */
    const val TRONSCAN_BASE_URL = "https://apilist.tronscanapi.com/"

    /**
     * Holds the currently selected [TronNetwork]. Initialised to the safe testnet
     * default and updated asynchronously from DataStore - no blocking IO on the
     * main thread during app start.
     */
    class ActiveNetworkRef(initial: TronNetwork) {
        private val ref = AtomicReference(initial)

        fun set(network: TronNetwork) {
            ref.set(network)
        }

        val current: TronNetwork get() = ref.get()
    }
}
