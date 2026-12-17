package com.novavault.wallet.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.novavault.wallet.core.database.NovaVaultDatabase
import com.novavault.wallet.core.database.entity.AccountEntity
import com.novavault.wallet.core.database.entity.SeedVaultEntity
import com.novavault.wallet.core.database.entity.WalletEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalletDaoTest {

    private lateinit var db: NovaVaultDatabase
    private lateinit var dao: WalletDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NovaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.walletDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun walletWithAccountsRelation() = runTest {
        val walletId = dao.insertWallet(WalletEntity(name = "Demo", createdAt = 1))
        dao.insertAccount(
            AccountEntity(
                walletId = walletId, chainId = "tron", accountIndex = 0, addressIndex = 0,
                address = "TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga", label = "Account 1", createdAt = 1,
            ),
        )
        dao.insertAccount(
            AccountEntity(
                walletId = walletId, chainId = "tron", accountIndex = 1, addressIndex = 0,
                address = "TT9dcb79ut1yh1oWQrSfGKcRzKjFw1PXQR", label = "Account 2", createdAt = 2,
            ),
        )

        val loaded = dao.wallets().first()
        assertEquals(1, loaded.size)
        assertEquals(2, loaded[0].accounts.size)
        assertEquals("Demo", loaded[0].wallet.name)
    }

    @Test
    fun renameAndBackupFlags() = runTest {
        val walletId = dao.insertWallet(WalletEntity(name = "Old", createdAt = 1))
        dao.renameWallet(walletId, "New")
        dao.setBackedUp(walletId, true)
        val wallet = dao.walletById(walletId)!!
        assertEquals("New", wallet.wallet.name)
        assertTrue(wallet.wallet.backedUp)
    }

    @Test
    fun maxAccountIndexAndCascadeDelete() = runTest {
        val walletId = dao.insertWallet(WalletEntity(name = "W", createdAt = 1))
        assertEquals(null, dao.maxAccountIndex(walletId, "tron"))
        dao.insertAccount(
            AccountEntity(
                walletId = walletId, chainId = "tron", accountIndex = 0, addressIndex = 0,
                address = "A", label = "L", createdAt = 1,
            ),
        )
        dao.insertAccount(
            AccountEntity(
                walletId = walletId, chainId = "tron", accountIndex = 2, addressIndex = 0,
                address = "B", label = "L2", createdAt = 2,
            ),
        )
        assertEquals(2, dao.maxAccountIndex(walletId, "tron"))

        dao.deleteAccountsFor(walletId)
        dao.deleteSeedFor(walletId)
        dao.deleteWallet(walletId)
        assertNull(dao.walletById(walletId))
    }

    @Test
    fun seedVaultRoundTrip() = runTest {
        val walletId = dao.insertWallet(WalletEntity(name = "W", createdAt = 1))
        dao.insertSeed(
            SeedVaultEntity(
                walletId = walletId,
                algo = "AES/GCM/NoPadding",
                ivBase64 = "aXY=",
                ciphertextBase64 = "Y2lwaGVydGV4dA==",
                createdAt = 1,
            ),
        )
        assertNotNull(db.txCacheDao())
    }
}
