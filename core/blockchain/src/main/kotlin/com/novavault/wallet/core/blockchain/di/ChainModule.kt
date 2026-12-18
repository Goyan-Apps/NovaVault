package com.novavault.wallet.core.blockchain.di

import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.blockchain.UnavailableChainAdapter
import com.novavault.wallet.core.blockchain.bitcoin.BitcoinChainAdapter
import com.novavault.wallet.core.blockchain.evm.EvmChainAdapter
import com.novavault.wallet.core.blockchain.rpc.JsonRpcClient
import com.novavault.wallet.core.blockchain.solana.SolanaChainAdapter
import com.novavault.wallet.core.blockchain.tron.TronChainAdapter
import com.novavault.wallet.core.common.model.Chain
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

/**
 * Multi-chain wiring. Adding a network = implement one ChainAdapter + add one
 * entry here; no feature module changes. Chains without an adapter keep the
 * honest [UnavailableChainAdapter] placeholder.
 */
@Module
@InstallIn(SingletonComponent::class)
object ChainModule {

    @Provides
    @Singleton
    fun provideChainRegistry(
        tronAdapter: TronChainAdapter,
        @Named("ethereum") ethereumAdapter: EvmChainAdapter,
        @Named("bnb") bnbAdapter: EvmChainAdapter,
        bitcoinAdapter: BitcoinChainAdapter,
        solanaAdapter: SolanaChainAdapter,
    ): ChainRegistry = ChainRegistry(
        listOf(
            tronAdapter,
            ethereumAdapter,
            bnbAdapter,
            bitcoinAdapter,
            solanaAdapter,
            // declared but not connected yet - reports NotAvailable
            UnavailableChainAdapter(Chain.POLYGON),
        ),
    )

    /** Ethereum mainnet (publicnode primary, cloudflare fallback). */
    @Provides
    @Singleton
    @Named("ethereum")
    fun provideEthereumAdapter(rpc: JsonRpcClient): EvmChainAdapter = EvmChainAdapter(
        chain = Chain.ETHEREUM,
        expectedChainIdHex = "0x1",
        rpcUrl = "https://ethereum-rpc.publicnode.com",
        fallbackRpcUrl = "https://cloudflare-eth.com",
        rpc = rpc,
        tokenContracts = listOf(
            "0xdAC17F958D2ee523a2206206994597C13D831ec7", // USDT
            "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48", // USDC
            "0xC02aaA39b223FE8D0A0e5C4F27eAD9083C756Cc2", // WETH
        ),
    )

    /** BNB Smart Chain mainnet (publicnode primary, binance dataseed fallback). */
    @Provides
    @Singleton
    @Named("bnb")
    fun provideBnbAdapter(rpc: JsonRpcClient): EvmChainAdapter = EvmChainAdapter(
        chain = Chain.BNB_SMART_CHAIN,
        expectedChainIdHex = "0x38",
        rpcUrl = "https://bsc-rpc.publicnode.com",
        fallbackRpcUrl = "https://bsc-dataseed.binance.org/",
        rpc = rpc,
        tokenContracts = listOf(
            "0x55d398326f99059fF775485246999027B3197955", // Binance-Peg USDT
            "0x8AC76a51cc950d9822D68b83fE1Ad97B32Cd580d", // Binance-Peg USDC
            "0xbb4CdB9CBd36B01bD1cBaEBF2De08d9173bc095c", // WBNB
            "0x0E09FaBB73Bd3Ade0a17ECC321fdD38719a4da51", // CAKE
        ),
    )

    @Provides
    @Singleton
    fun provideBitcoinAdapter(api: com.novavault.wallet.core.network.api.EsploraApi): BitcoinChainAdapter =
        BitcoinChainAdapter(api)

    @Provides
    @Singleton
    fun provideSolanaAdapter(rpc: JsonRpcClient): SolanaChainAdapter = SolanaChainAdapter(
        rpc = rpc,
        rpcUrl = "https://api.mainnet-beta.solana.com",
    )

    /** Shared read-only JSON-RPC transport for EVM + Solana adapters. */
    @Provides
    @Singleton
    fun provideJsonRpcClient(
        okHttpClient: okhttp3.OkHttpClient,
        json: kotlinx.serialization.json.Json,
        @com.novavault.wallet.core.common.di.IoDispatcher ioDispatcher: kotlinx.coroutines.CoroutineDispatcher,
    ): JsonRpcClient = JsonRpcClient(okHttpClient, json, ioDispatcher)
}
