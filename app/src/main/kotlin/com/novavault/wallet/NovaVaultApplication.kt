package com.novavault.wallet

import android.app.Application
import com.novavault.wallet.core.common.model.AppInfo
import com.novavault.wallet.di.NetworkSwitchObserver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@HiltAndroidApp
class NovaVaultApplication : Application() {

    /** Kicks off network-scoped cache invalidation on network switches. */
    @Inject
    lateinit var networkSwitchObserver: NetworkSwitchObserver
}

@Module
@InstallIn(SingletonComponent::class)
object AppInfoModule {

    @Provides
    @Singleton
    fun provideAppInfo(): AppInfo = AppInfo(
        versionName = BuildConfig.VERSION_NAME,
        buildType = BuildConfig.BUILD_TYPE,
    )
}
