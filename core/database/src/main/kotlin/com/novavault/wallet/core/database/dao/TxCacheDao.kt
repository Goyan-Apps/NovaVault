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

    @Query("SELECT * FROM transaction_cache WHERE address = :address ORDER BY fetchedAt DESC LIMIT 1")
    suspend fun latestFor(address: String): TransactionCacheEntity?

    @Query("DELETE FROM transaction_cache WHERE fetchedAt < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)
}
