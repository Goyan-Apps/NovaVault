package com.novavault.wallet.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.novavault.wallet.core.database.entity.AccountEntity
import com.novavault.wallet.core.database.entity.SeedVaultEntity
import com.novavault.wallet.core.database.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

data class WalletWithAccounts(
    @Embedded val wallet: WalletEntity,
    @Relation(parentColumn = "id", entityColumn = "walletId")
    val accounts: List<AccountEntity>,
)

@Dao
interface WalletDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeed(seed: SeedVaultEntity)

    @Transaction
    @Query("SELECT * FROM wallets ORDER BY createdAt ASC")
    fun wallets(): Flow<List<WalletWithAccounts>>

    @Transaction
    @Query("SELECT * FROM wallets WHERE id = :walletId")
    suspend fun walletById(walletId: Long): WalletWithAccounts?

    @Query("SELECT * FROM accounts WHERE walletId = :walletId ORDER BY accountIndex ASC")
    suspend fun accountsFor(walletId: Long): List<AccountEntity>

    @Query("SELECT MAX(accountIndex) FROM accounts WHERE walletId = :walletId AND chainId = :chainId")
    suspend fun maxAccountIndex(walletId: Long, chainId: String): Int?

    @Query("UPDATE wallets SET name = :name WHERE id = :walletId")
    suspend fun renameWallet(walletId: Long, name: String)

    @Query("UPDATE wallets SET backedUp = :backedUp WHERE id = :walletId")
    suspend fun setBackedUp(walletId: Long, backedUp: Boolean)

    @Query("DELETE FROM accounts WHERE walletId = :walletId")
    suspend fun deleteAccountsFor(walletId: Long)

    @Query("DELETE FROM seed_vault WHERE walletId = :walletId")
    suspend fun deleteSeedFor(walletId: Long)

    @Query("SELECT * FROM seed_vault WHERE walletId = :walletId")
    suspend fun getSeed(walletId: Long): SeedVaultEntity?

    @Query("DELETE FROM wallets WHERE id = :walletId")
    suspend fun deleteWallet(walletId: Long)
}
