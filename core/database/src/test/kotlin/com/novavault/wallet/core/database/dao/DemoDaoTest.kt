package com.novavault.wallet.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.novavault.wallet.core.database.NovaVaultDatabase
import com.novavault.wallet.core.database.entity.DemoAssetEntity
import com.novavault.wallet.core.database.entity.DemoProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DemoDaoTest {

    private lateinit var db: NovaVaultDatabase
    private lateinit var dao: DemoDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NovaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.demoDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun asset(profileId: Long, symbol: String, amount: String) = DemoAssetEntity(
        profileId = profileId,
        symbol = symbol,
        name = "Test $symbol",
        chainId = "tron",
        amountText = amount,
        priceOverrideText = null,
        glyph = symbol.take(2),
        contractAddress = null,
    )

    @Test
    fun profilesRoundTripAndActiveFlag() = runTest {
        val id1 = dao.insertProfile(DemoProfileEntity(name = "Main demo", createdAt = 1))
        val id2 = dao.insertProfile(DemoProfileEntity(name = "Second demo", createdAt = 2))

        dao.setActiveProfile(id2)
        val profiles = dao.profiles().first()
        assertEquals(2, profiles.size)
        assertEquals(id2, dao.activeProfile()?.id)

        dao.setActiveProfile(id1)
        assertEquals(id1, dao.activeProfile()?.id)
    }

    @Test
    fun assetsInsertUpdateDelete() = runTest {
        val pid = dao.insertProfile(DemoProfileEntity(name = "P", createdAt = 1))
        dao.insertAsset(asset(pid, "NUSD", "100"))
        dao.insertAsset(asset(pid, "GLD", "5"))

        var assets = dao.assetsForOnce(pid)
        assertEquals(2, assets.size)

        val nusd = assets.first { it.symbol == "NUSD" }
        dao.updateAssetAmount(nusd.id, "250")
        assets = dao.assetsForOnce(pid)
        assertEquals("250", assets.first { it.symbol == "NUSD" }.amountText)

        dao.deleteAsset(assets.first { it.symbol == "GLD" }.id)
        assertEquals(1, dao.assetsForOnce(pid).size)
    }

    @Test
    fun replaceAssetsIsAtomic() = runTest {
        val pid = dao.insertProfile(DemoProfileEntity(name = "P", createdAt = 1))
        dao.insertAsset(asset(pid, "OLD1", "1"))
        dao.insertAsset(asset(pid, "OLD2", "2"))

        dao.replaceAssets(pid, listOf(asset(pid, "NEW1", "10"), asset(pid, "NEW2", "20"), asset(pid, "NEW3", "30")))
        val assets = dao.assetsForOnce(pid)
        assertEquals(3, assets.size)
        assertTrue(assets.all { it.symbol.startsWith("NEW") })
    }

    @Test
    fun zeroAmountsClearsProfileBalances() = runTest {
        val pid = dao.insertProfile(DemoProfileEntity(name = "P", createdAt = 1))
        dao.insertAsset(asset(pid, "A", "123.45"))
        dao.insertAsset(asset(pid, "B", "999"))
        dao.zeroAmountsFor(pid)
        assertTrue(dao.assetsForOnce(pid).all { it.amountText == "0" })
    }

    @Test
    fun deletingMissingProfileReturnsNull() = runTest {
        assertNull(dao.profileById(1234L))
    }
}
