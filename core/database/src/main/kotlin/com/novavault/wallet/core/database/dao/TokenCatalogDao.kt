package com.novavault.wallet.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.novavault.wallet.core.database.entity.TokenCatalogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Token catalog storage. Seed entries (source = 'seed') are verified and always
 * available offline; dynamic entries are refreshed from Tronscan and never
 * overwrite seed rows.
 */
@Dao
interface TokenCatalogDao {

    @Query("SELECT * FROM token_catalog ORDER BY verified DESC, holdersCount DESC, symbol ASC LIMIT :limit OFFSET :offset")
    fun page(limit: Int, offset: Int): List<TokenCatalogEntity>

    @Query(
        "SELECT * FROM token_catalog WHERE " +
            "symbol LIKE '%' || :query || '%' OR name LIKE '%' || :query || '%' OR contract = :query " +
            "ORDER BY verified DESC, holdersCount DESC, symbol ASC LIMIT :limit OFFSET :offset",
    )
    fun search(query: String, limit: Int, offset: Int): List<TokenCatalogEntity>

    @Query("SELECT * FROM token_catalog WHERE stablecoin = 1 ORDER BY verified DESC, holdersCount DESC, symbol ASC LIMIT :limit OFFSET :offset")
    fun stablecoins(limit: Int, offset: Int): List<TokenCatalogEntity>

    @Query("SELECT * FROM token_catalog WHERE contract = :contract LIMIT 1")
    suspend fun byContract(contract: String): TokenCatalogEntity?

    @Query("SELECT * FROM token_catalog WHERE UPPER(symbol) = :symbol AND verified = 1 LIMIT 1")
    suspend fun verifiedBySymbol(symbol: String): TokenCatalogEntity?

    @Query("SELECT * FROM token_catalog WHERE source = 'seed'")
    fun seedEntries(): List<TokenCatalogEntity>

    @Query("SELECT COUNT(*) FROM token_catalog")
    suspend fun count(): Int

    @Query("SELECT MAX(updatedAt) FROM token_catalog WHERE source != 'seed'")
    fun lastDynamicRefresh(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<TokenCatalogEntity>)

    @Query("DELETE FROM token_catalog WHERE source = 'seed'")
    suspend fun deleteSeed()

    @Query("DELETE FROM token_catalog WHERE source != 'seed'")
    suspend fun deleteDynamic()
}
