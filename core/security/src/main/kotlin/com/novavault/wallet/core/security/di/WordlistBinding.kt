package com.novavault.wallet.core.security.di

import com.novavault.wallet.core.security.wordlist.Bip39Wordlist
import com.novavault.wallet.core.security.wordlist.Wordlist
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class WordlistBinding {

    @Binds
    abstract fun bindWordlist(impl: Bip39Wordlist): Wordlist
}
