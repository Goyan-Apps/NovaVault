package com.novavault.wallet.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.novavault.wallet.core.database.NovaVaultDatabase
import com.novavault.wallet.core.database.entity.TransactionCacheEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Cached transactions must never leak across networks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TxCacheIsolationTest {

    private lateinit var db: NovaVaultDatabase
    private lateinit var dao: TxCacheDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NovaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.txCacheDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun sameAddressDifferentNetworksAreIsolated() = runTest {
        dao.upsert(entry("nile", "ADDR", "{\"txs\":1}", fetchedAt = 100))
        dao.upsert(entry("mainnet", "ADDR", "{\"txs\":2}", fetchedAt = 200))

        val nile = dao.latestFor("nile", "ADDR")
        val mainnet = dao.latestFor("mainnet", "ADDR")

        assertEquals("{\"txs\":1}", nile?.payloadJson)
        assertEquals("{\"txs\":2}", mainnet?.payloadJson)
    }

    @Test
    fun missingNetworkReturnsNull() = runTest {
        dao.upsert(entry("nile", "ADDR", "{}", 1))
        assertNull(dao.latestFor("shasta", "ADDR"))
        assertNull(dao.latestFor("nile", "OTHER"))
    }

    @Test
    fun upsertReplacesLatestPerNetworkAndAddress() = runTest {
        dao.upsert(entry("nile", "ADDR", "old", 1))
        dao.upsert(entry("nile", "ADDR", "new", 2))
        assertEquals("new", dao.latestFor("nile", "ADDR")?.payloadJson)
    }

    private fun entry(networkId: String, address: String, payload: String, fetchedAt: Long) =
        TransactionCacheEntity(networkId = networkId, address = address, payloadJson = payload, fetchedAt = fetchedAt)
}
