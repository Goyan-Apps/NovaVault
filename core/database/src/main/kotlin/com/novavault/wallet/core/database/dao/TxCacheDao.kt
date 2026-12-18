package com.novavault.wallet.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.novavault.wallet.core.database.entity.TransactionCacheEntity

@Dao
interface TxCacheDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TransactionCacheEntity)

    /** Strictly scoped to a network so cached rows never leak across networks. */
    @Query(
        "SELECT * FROM transaction_cache WHERE networkId = :networkId AND address = :address " +
            "ORDER BY fetchedAt DESC LIMIT 1",
    )
    suspend fun latestFor(networkId: String, address: String): TransactionCacheEntity?

    @Query("DELETE FROM transaction_cache WHERE fetchedAt < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)

    @Query("DELETE FROM transaction_cache")
    suspend fun clearAll()
}
