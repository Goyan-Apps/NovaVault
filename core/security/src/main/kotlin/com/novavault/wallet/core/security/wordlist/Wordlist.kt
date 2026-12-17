package com.novavault.wallet.core.security.wordlist

/** Narrow interface so ViewModels can be tested with tiny fake word lists. */
interface Wordlist {
    val all: List<String>
    fun contains(word: String): Boolean
    fun indexOf(word: String): Int
}

@javax.inject.Singleton
class Bip39Wordlist @javax.inject.Inject constructor(
    private val provider: WordlistProvider,
) : Wordlist {
    override val all: List<String> get() = provider.all
    override fun contains(word: String): Boolean = provider.contains(word)
    override fun indexOf(word: String): Int = provider.indexOf(word)
}
