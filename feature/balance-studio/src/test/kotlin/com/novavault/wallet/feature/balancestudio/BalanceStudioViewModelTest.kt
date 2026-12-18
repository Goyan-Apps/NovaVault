package com.novavault.wallet.feature.balancestudio

import com.novavault.wallet.core.database.data.CatalogReferencePrices
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.TokenCatalogRepository
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.network.api.MarketDataApi
import com.novavault.wallet.core.network.api.TronTokenCatalogApi
import com.novavault.wallet.core.network.dto.CoinCatalogRowDto
import com.novavault.wallet.core.network.dto.CoinContractDto
import com.novavault.wallet.core.network.dto.CoinMarketDto
import com.novavault.wallet.core.network.dto.MarketChartDto
import com.novavault.wallet.core.network.dto.TronscanTokenDto
import com.novavault.wallet.core.network.dto.TronscanTokenListDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** USDT mainnet contract (verified during catalog generation). */
private const val USDT_CONTRACT = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"

/**
 * End-to-end Balance Studio logic with a real in-memory Room database and a
 * real catalog repository: pick a REAL token from the catalog, edit quantity,
 * edit price, apply, and verify persistence and totals.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BalanceStudioViewModelTest {

    private val mainDispatcher = UnconfinedTestDispatcher()
    private val io: CoroutineDispatcher = mainDispatcher

    private lateinit var vm: BalanceStudioViewModel
    private lateinit var demoRepository: DemoRepository
    private lateinit var catalogRepository: TokenCatalogRepository

    private class FakeCatalogApi : TronTokenCatalogApi {
        var fail = true
        override suspend fun tokens(limit: Int, start: Int, contract: String?): TronscanTokenListDto {
            if (fail) throw java.io.IOException("offline")
            return TronscanTokenListDto(0, emptyList())
        }
    }

    private class FakeMarketApi : MarketDataApi {
        override suspend fun markets(
            currency: String,
            order: String,
            perPage: Int,
            page: Int,
            sparkline: Boolean,
        ): List<CoinMarketDto> = emptyList()

        override suspend fun tokenByContract(
            platform: String,
            contract: String,
            localization: Boolean,
            tickers: Boolean,
            marketData: Boolean,
            communityData: Boolean,
            developerData: Boolean,
        ): CoinContractDto = CoinContractDto()

        override suspend fun marketChart(coinId: String, currency: String, days: Int): MarketChartDto =
            MarketChartDto(prices = emptyList())

        override suspend fun tronEcosystemMarkets(
            currency: String,
            category: String,
            order: String,
            perPage: Int,
            page: Int,
            sparkline: Boolean,
        ): List<CoinCatalogRowDto> = listOf(
            CoinCatalogRowDto(id = "tether", symbol = "usdt", name = "Tether", current_price = 0.9987, image = null),
        )
    }

    /**
     * Drains queued coroutine continuations AND waits for Room's real executor
     * threads, so the VM's async init and persistence complete deterministically.
     */
    private fun settle() {
        repeat(24) {
            mainDispatcher.scheduler.advanceUntilIdle()
            Thread.sleep(25)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.novavault.wallet.core.database.NovaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        demoRepository = DemoRepository(db.demoDao(), io)
        catalogRepository = TokenCatalogRepository(FakeCatalogApi(), db.tokenCatalogDao(), io)
        vm = BalanceStudioViewModel(
            demoRepository = demoRepository,
            catalogRepository = catalogRepository,
            referencePrices = CatalogReferencePrices(FakeMarketApi(), io),
            ioDispatcher = io,
        )
        // The VM seeds its profile/catalog asynchronously; wait until the initial
        // reload has landed so tests interact with a settled state.
        awaitReady()
    }

    private fun awaitReady() {
        repeat(150) {
            mainDispatcher.scheduler.advanceUntilIdle()
            if (!vm.state.value.loading) return
            Thread.sleep(20)
        }
        org.junit.Assert.fail("BalanceStudioViewModel did not finish loading in time")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun usdtToken() = CatalogToken(
        contract = USDT_CONTRACT,
        symbol = "USDT",
        name = "Tether USD",
        decimals = 6,
        logoUrl = null,
        verified = true,
        stablecoin = true,
        holdersCount = 76_994_117,
        source = CatalogToken.Source.SEED,
    )

    @Test
    fun addingRealCatalogTokenStagesItWithReferencePrice() {
        vm.addCatalogToken(usdtToken())
        settle()
        val staged = vm.state.value.staged
        assertEquals(1, staged.size)
        val asset = staged.first()
        assertEquals("USDT", asset.symbol)
        assertTrue(asset.isRealToken)
        assertEquals(USDT_CONTRACT, asset.tokenId)
        assertEquals(6, asset.decimals)
        // reference price prefilled from the CoinGecko catalog row, flagged as reference
        assertEquals("0.9987", asset.priceText)
        assertTrue(asset.priceIsReference)
        // editing the price clears the reference flag
        vm.updatePrice(USDT_CONTRACT, "1.05")
        settle()
        assertFalse(vm.state.value.staged.first().priceIsReference)
    }

    @Test
    fun totalUpdatesImmediatelyWhenQuantityChanges() {
        vm.addCatalogToken(usdtToken())
        settle()
        vm.updateAmount(USDT_CONTRACT, "100")
        settle()
        vm.updatePrice(USDT_CONTRACT, "1")
        settle()
        val total = vm.state.value.stagedTotalText
        assertEquals("$100.00", total)
        vm.updateAmount(USDT_CONTRACT, "250")
        settle()
        assertEquals("$250.00", vm.state.value.stagedTotalText)
    }

    @Test
    fun invalidAmountBlocksApply() {
        vm.addCatalogToken(usdtToken())
        settle()
        vm.updateAmount(USDT_CONTRACT, "abc")
        settle()
        vm.apply()
        settle()
        assertTrue(vm.state.value.amountError)
        // nothing persisted
        assertTrue(vm.state.value.persistedTotalText == "$0.00")
    }

    @Test
    fun applyPersistsAssetsAndTotals() {
        vm.addCatalogToken(usdtToken())
        settle()
        vm.updateAmount(USDT_CONTRACT, "42")
        settle()
        vm.updatePrice(USDT_CONTRACT, "2")
        settle()
        vm.apply()
        settle()
        val state = vm.state.value
        assertFalse(state.dirty)
        assertEquals("$84.00", state.persistedTotalText)
        assertEquals(1, state.staged.size)
    }

    @Test
    fun removeAssetWorks() {
        vm.addCatalogToken(usdtToken())
        settle()
        vm.removeAsset(USDT_CONTRACT)
        settle()
        assertTrue(vm.state.value.staged.isEmpty())
        assertTrue(vm.state.value.dirty)
    }

    @Test
    fun portfolioLifecycleCreateRenameSwitchDelete() {
        vm.createProfile("Alpha")
        settle()
        val alphaId = vm.state.value.activeProfileId!!
        vm.addCatalogToken(usdtToken())
        settle()
        vm.updateAmount(USDT_CONTRACT, "10")
        settle()
        vm.apply()
        settle()

        vm.createProfile("Beta")
        settle()
        val betaId = vm.state.value.activeProfileId!!
        assertTrue(betaId != alphaId)
        // new profile starts empty
        assertEquals(0, vm.state.value.staged.size)

        vm.renameProfile(betaId, "Beta Renamed")
        settle()
        assertTrue(vm.state.value.profiles.first { it.id == betaId }.name == "Beta Renamed")

        // switching back restores Alpha's persisted portfolio
        vm.switchProfile(alphaId)
        settle()
        assertEquals(1, vm.state.value.staged.size)

        // deleting the active profile falls back to a default profile
        vm.deleteProfile(alphaId)
        settle()
        val afterDelete = vm.state.value.activeProfileId
        assertNotNull(afterDelete)
        assertFalse(vm.state.value.profiles.any { it.id == alphaId })
    }

    @Test
    fun catalogSearchFindsSeedTokensOffline() {
        // init already loaded page 0 offline (seed only)
        vm.catalogSetQuery("usdt")
        settle()
        val entries = vm.state.value.catalog.entries
        assertTrue(entries.any { it.symbol == "USDT" && it.contract == USDT_CONTRACT })
    }
}
