package com.novavault.wallet.core.blockchain.live

import com.novavault.wallet.core.blockchain.bitcoin.BitcoinChainAdapter
import com.novavault.wallet.core.blockchain.evm.EvmChainAdapter
import com.novavault.wallet.core.blockchain.rpc.JsonRpcClient
import com.novavault.wallet.core.blockchain.solana.SolanaChainAdapter
import com.novavault.wallet.core.blockchain.tron.TokenMetadataProvider
import com.novavault.wallet.core.blockchain.tron.TronChainAdapter
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.network.api.EsploraApi
import com.novavault.wallet.core.network.api.TronApi
import com.novavault.wallet.core.security.crypto.Base58Check
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * LIVE connectivity and data-retrieval verification for the Phase 1 networks.
 *
 * These tests hit the real public endpoints and therefore only run when the
 * LIVE_NET=1 environment variable is set (CI runs offline and skips them via
 * the JUnit assumption; results were produced and recorded in the README).
 * A network is considered connected only when these pass.
 */
class Phase1LiveConnectivityTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }
    private val okHttp = OkHttpClient()
    private val rpc = JsonRpcClient(okHttp, json, Dispatchers.IO)

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val ethAdapter = EvmChainAdapter(
        chain = Chain.ETHEREUM,
        expectedChainIdHex = "0x1",
        rpcUrl = "https://ethereum-rpc.publicnode.com",
        fallbackRpcUrl = "https://cloudflare-eth.com",
        rpc = rpc,
        tokenContracts = listOf("0xdAC17F958D2ee523a2206206994597C13D831ec7"), // USDT
    )
    private val bnbAdapter = EvmChainAdapter(
        chain = Chain.BNB_SMART_CHAIN,
        expectedChainIdHex = "0x38",
        rpcUrl = "https://bsc-rpc.publicnode.com",
        fallbackRpcUrl = "https://bsc-dataseed.binance.org/",
        rpc = rpc,
        tokenContracts = listOf("0x55d398326f99059fF775485246999027B3197955"), // Binance-Peg USDT
    )
    private val bitcoinAdapter = BitcoinChainAdapter(
        retrofit("https://blockstream.info/api/").create(EsploraApi::class.java),
    )
    private val solanaAdapter = SolanaChainAdapter(rpc, "https://api.mainnet-beta.solana.com")
    private val tronAdapter = TronChainAdapter(
        api = retrofit("https://api.trongrid.io/").create(TronApi::class.java),
        metadataProvider = object : TokenMetadataProvider {
            override suspend fun metadataForContract(contract: String) = null
        },
    )

    @Before
    fun onlyRunWhenLiveNetIsRequested() {
        assumeTrue("Set LIVE_NET=1 to run live connectivity tests", System.getenv("LIVE_NET") == "1")
    }

    @Test
    fun ethereumMainnetStatusAndBalances() = runTest {
        val address = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045" // well-known public address
        val status = (ethAdapter.networkStatus() as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("ETH status failed", status)
        assertTrue("ETH not reachable", status!!.isReachable)
        assertTrue(status.latestBlockHeight!! > 0)
        val balances = (ethAdapter.getBalances(address) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("ETH balances failed", balances)
        assertTrue(balances!!.any { it.asset.kind == AssetKind.NATIVE && it.asset.symbol == "ETH" })
    }

    @Test
    fun bnbSmartChainStatusAndBalances() = runTest {
        val address = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"
        val status = (bnbAdapter.networkStatus() as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("BNB status failed", status)
        assertTrue("BNB not reachable", status!!.isReachable)
        val balances = (bnbAdapter.getBalances(address) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("BNB balances failed", balances)
        assertTrue(balances!!.any { it.asset.kind == AssetKind.NATIVE && it.asset.symbol == "BNB" })
    }

    @Test
    fun bitcoinMainnetStatusAndBalances() = runTest {
        val address = "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2"
        val status = (bitcoinAdapter.networkStatus() as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("BTC status failed", status)
        assertTrue("BTC not reachable", status!!.isReachable)
        assertTrue(status.latestBlockHeight!! > 0)
        val balances = (bitcoinAdapter.getBalances(address) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("BTC balances failed", balances)
        assertTrue(balances!!.any { it.asset.kind == AssetKind.NATIVE && it.asset.symbol == "BTC" })
        val txs = (bitcoinAdapter.getTransactions(address, 5) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("BTC txs failed", txs)
    }

    @Test
    fun solanaMainnetStatusAndBalances() = runTest {
        val address = "11111111111111111111111111111111" // system program, valid pubkey
        val status = (solanaAdapter.networkStatus() as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("SOL status failed", status)
        assertTrue("SOL not reachable", status!!.isReachable)
        val balances = (solanaAdapter.getBalances(address) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("SOL balances failed", balances)
        assertTrue(balances!!.any { it.asset.kind == AssetKind.NATIVE && it.asset.symbol == "SOL" })
    }

    @Test
    fun tronMainnetStatusAndBalances() = runTest {
        // structurally valid mainnet address (base58check, 0x41 prefix) with no activity
        val address = Base58Check.encode(byteArrayOf(0x41) + ByteArray(20) { (it + 1).toByte() })
        assertTrue(tronAdapter.validateAddress(address))
        val status = (tronAdapter.networkStatus() as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("TRX status failed", status)
        assertTrue("TRON not reachable", status!!.isReachable)
        val balances = (tronAdapter.getBalances(address) as? DataResult.Success)?.data
        org.junit.Assert.assertNotNull("TRX balances failed", balances)
        assertTrue(balances!!.any { it.asset.kind == AssetKind.NATIVE && it.asset.symbol == "TRX" })
        assertEquals(
            0,
            java.math.BigDecimal.ZERO.compareTo(
                balances.first { it.asset.kind == AssetKind.NATIVE }.normalizedAmount,
            ),
        )
    }
}
