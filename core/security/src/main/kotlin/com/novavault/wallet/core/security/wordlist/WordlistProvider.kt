package com.novavault.wallet.core.security.wordlist

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The official BIP-0039 English wordlist (2048 words) bundled as a raw resource.
 * The resource is checksum-verified by unit tests against canonical BIP39 vectors.
 */
@Singleton
class WordlistProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val words: List<String> by lazy {
        context.resources.openRawResource(com.novavault.wallet.core.security.R.raw.bip39_english)
            .bufferedReader()
            .useLines { lines -> lines.map { it.trim() }.filter { it.isNotEmpty() }.toList() }
    }

    val all: List<String> get() = words

    fun contains(word: String): Boolean = words.binarySearch(word) >= 0

    fun indexOf(word: String): Int = words.binarySearch(word)


}
