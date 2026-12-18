package com.novavault.wallet.core.database.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.novavault.wallet.core.database.NovaVaultDatabase
import com.novavault.wallet.core.database.entity.TokenCatalogEntity
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.database.model.TronSeedCatalog
import com.novavault.wallet.core.network.api.TronTokenCatalogApi
import com.novavault.wallet.core.network.dto.TronscanTokenDto
import com.novavault.wallet.core.network.dto.TronscanTokenListDto
import kotlinx.coroutines.test.runTest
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

/** Real Tron contracts reused across assertions (all structurally valid). */
private const val USDT = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TokenCatalogRepositoryTest {

    private lateinit var db: NovaVaultDatabase
    private lateinit var api: FakeCatalogApi
    private lateinit var repo: TokenCatalogRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NovaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        api = FakeCatalogApi()
        repo = TokenCatalogRepository(api, db.tokenCatalogDao(), kotlinx.coroutines.Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun ensureSeededInsertsVerifiedSeedTokens() = runTest {
        repo.ensureSeeded()
        val page = repo.page(TokenCatalogRepository.Category.All, "", 100, 0)
        assertTrue(page.size >= TronSeedCatalog.entries.size)
        val usdt = page.firstOrNull { it.symbol == "USDT" }
        assertNotNull("USDT must be in the seed catalog", usdt)
        assertTrue(usdt!!.verified)
        assertTrue(usdt.stablecoin)
        assertEquals(6, usdt.decimals)
    }

    @Test
    fun seedingIsIdempotent() = runTest {
        repo.ensureSeeded()
        repo.ensureSeeded()
        val page = repo.page(TokenCatalogRepository.Category.All, "", 200, 0)
        assertEquals(1, page.count { it.symbol == "USDT" })
    }

    @Test
    fun dynamicTokensAreValidatedDedupedAndFlaggedUnverified() = runTest {
        repo.ensureSeeded()
        // A structurally valid contract that is NOT in the seed catalog.
        val freshContract = com.novavault.wallet.core.security.crypto.Base58Check.encode(
            ByteArray(21) { i -> if (i == 0) 0x41 else (0x30 + i).toByte() },
        )
        api.pages = listOf(
            pageOf(
                validToken(freshContract, "NEW", "Brand New Token", 18, holders = 811_935),
                // spam: garbage name
                TronscanTokenDto(contract_address = "TYiNSHdcziCdU1rPWUqdWi4H69f8RhZ8U9", symbol = "SSWW", name = "\ufffd\ufffd\ufffd", decimals = 18, holders_count = 5_000),
                // spam: too few holders
                TronscanTokenDto(contract_address = "TFdGjtHorGGDLBYge3JhPMS76H5xcqXHjs", symbol = "LONG", name = "Long Token", decimals = 6, holders_count = 12),
                // spam: invalid contract (fails checksum)
                TronscanTokenDto(contract_address = "not-a-contract", symbol = "FAKE", name = "Fake", decimals = 6, holders_count = 9_999),
                // spam: absurd decimals
                TronscanTokenDto(contract_address = "TU1w5rMwdNe69KWb3X9pxpbSA8LNUySVND", symbol = "LT", name = "LT", decimals = 99, holders_count = 9_999),
            ),
        )
        val result = repo.refresh(maxPages = 1)
        assertTrue(result.providerReached)
        // only the fresh token survives
        assertEquals(1, result.added)
        val added = repo.byContract(freshContract)
        assertNotNull(added)
        assertEquals("NEW", added!!.symbol)
        assertFalse("dynamic rows are never auto-verified", added.verified)
        // USDT still exactly once (dedup + seed priority)
        assertEquals(1, repo.page(TokenCatalogRepository.Category.All, "USDT", 10, 0).count { it.symbol == "USDT" })
    }

    @Test
    fun refreshFailureKeepsCachedCatalogWithoutFabrication() = runTest {
        repo.ensureSeeded()
        api.fail = true
        val result = repo.refresh()
        assertFalse(result.providerReached)
        // catalog still serves the verified seed - nothing invented
        val page = repo.page(TokenCatalogRepository.Category.All, "", 10, 0)
        assertTrue(page.isNotEmpty())
    }

    @Test
    fun stablecoinCategoryContainsOnlyStablecoins() = runTest {
        repo.ensureSeeded()
        val stablecoins = repo.page(TokenCatalogRepository.Category.Stablecoins, "", 50, 0)
        assertTrue(stablecoins.isNotEmpty())
        assertTrue(stablecoins.all { it.stablecoin })
        assertTrue(stablecoins.any { it.symbol == "USDT" })
        assertTrue(stablecoins.none { it.symbol == "JST" })
    }

    @Test
    fun searchMatchesSymbolNameAndNative() = runTest {
        repo.ensureSeeded()
        val usdt = repo.page(TokenCatalogRepository.Category.All, "tether", 10, 0)
        assertTrue(usdt.any { it.symbol == "USDT" })
        val contractSearch = repo.page(TokenCatalogRepository.Category.All, USDT, 10, 0)
        assertTrue(contractSearch.any { it.contract == USDT })
        val native = repo.page(TokenCatalogRepository.Category.All, "trx", 10, 0)
        assertTrue(native.firstOrNull()?.isNative == true)
    }

    @Test
    fun metadataProviderResolvesCatalogTokensOnly() = runTest {
        repo.ensureSeeded()
        val usdtMeta = repo.metadataForContract(USDT)
        assertNotNull(usdtMeta)
        assertEquals("USDT", usdtMeta!!.symbol)
        assertEquals(6, usdtMeta.decimals)
        assertNull(repo.metadataForContract("TRX-native"))
        assertNull(repo.metadataForContract("TUnknowncontractaddress0000000000000"))
    }

    @Test
    fun validationRulesRejectGarbage() {
        fun dto(
            contract: String,
            symbol: String,
            name: String,
            decimals: Int = 6,
            holders: Long? = 9_999,
        ) = TronscanTokenDto(contract_address = contract, symbol = symbol, name = name, decimals = decimals, holders_count = holders)

        assertNull(repo.validateDynamicToken(dto("bad-address", "A", "A")))
        assertNull(repo.validateDynamicToken(dto(USDT, "", "Empty symbol")))
        assertNull(repo.validateDynamicToken(dto(USDT, "WAYTOOLONGSYM", "Long symbol")))
        assertNull(repo.validateDynamicToken(dto(USDT, "OK", "This token name is far too long to be shown in the picker and gets dropped right away x")))
        assertNull(repo.validateDynamicToken(dto(USDT, "OK", "OK", decimals = -1)))
        assertNull(repo.validateDynamicToken(dto(USDT, "OK", "OK", holders = null)))
        assertNull(repo.validateDynamicToken(dto(USDT, "OK", "OK", holders = 5)))
        assertNull(repo.validateDynamicToken(dto(USDT, "OK NAME", "Space in symbol")))
        assertNotNull(repo.validateDynamicToken(dto(USDT, "OK", "Fine token")))
    }

    @Test
    fun stablecoinHeuristicIsExplicitAndConservative() {
        assertTrue(repo.looksLikeStablecoin("USDT"))
        assertTrue(repo.looksLikeStablecoin("usd1"))
        assertTrue(repo.looksLikeStablecoin("USDJ"))
        assertFalse("prefix-only guessing is not allowed", repo.looksLikeStablecoin("USDWON"))
        assertFalse(repo.looksLikeStablecoin("TRX"))
    }

    // ---- helpers ----

    private fun validToken(contract: String, symbol: String, name: String, decimals: Int, holders: Long) =
        TronscanTokenDto(contract_address = contract, symbol = symbol, name = name, decimals = decimals, holders_count = holders)

    private fun pageOf(vararg tokens: TronscanTokenDto) =
        TronscanTokenListDto(total = tokens.size.toLong(), trc20_tokens = tokens.toList())

    private class FakeCatalogApi : TronTokenCatalogApi {
        var pages: List<TronscanTokenListDto> = emptyList()
        var fail = false

        override suspend fun tokens(limit: Int, start: Int, contract: String?): TronscanTokenListDto {
            if (fail) throw java.io.IOException("provider down")
            val index = start / limit
            return pages.getOrNull(index) ?: TronscanTokenListDto(total = 0, trc20_tokens = emptyList())
        }
    }
}
