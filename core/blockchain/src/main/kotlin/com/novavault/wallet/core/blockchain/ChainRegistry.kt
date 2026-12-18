package com.novavault.wallet.core.blockchain

import com.novavault.wallet.core.common.model.Chain
import javax.inject.Inject
import javax.inject.Singleton

/** Lookup of adapters per chain; the single place feature modules talk to. */
@Singleton
class ChainRegistry @Inject constructor(
    private val adapters: List<@JvmSuppressWildcards ChainAdapter>,
) {
    fun adapterFor(chain: Chain): ChainAdapter? = adapters.firstOrNull { it.chain == chain }

    fun supportedChains(): List<Chain> = adapters.map { it.chain }
}
