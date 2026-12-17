package com.novavault.wallet.core.security.di

import com.novavault.wallet.core.security.crypto.AndroidKeystoreCipher
import com.novavault.wallet.core.security.crypto.TextCipher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {

    @Binds
    abstract fun bindTextCipher(impl: AndroidKeystoreCipher): TextCipher
}
