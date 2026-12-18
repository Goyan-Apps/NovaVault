package com.novavault.wallet.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.novavault.wallet.core.database.entity.DemoAssetEntity
import com.novavault.wallet.core.database.entity.DemoProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DemoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: DemoProfileEntity): Long

    @Query("UPDATE demo_profiles SET name = :name WHERE id = :profileId")
    suspend fun renameProfile(profileId: Long, name: String)

    @Query("DELETE FROM demo_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("SELECT * FROM demo_profiles ORDER BY createdAt ASC")
    fun profiles(): Flow<List<DemoProfileEntity>>

    @Query("SELECT * FROM demo_profiles WHERE id = :profileId")
    suspend fun profileById(profileId: Long): DemoProfileEntity?

    @Query("SELECT * FROM demo_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun activeProfile(): DemoProfileEntity?

    @Transaction
    suspend fun setActiveProfile(profileId: Long) {
        clearActiveFlags()
        markActive(profileId)
    }

    @Query("UPDATE demo_profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE demo_profiles SET isActive = 1 WHERE id = :profileId")
    suspend fun markActive(profileId: Long)

    /** Assets in the user's manual order; hidden (enabled = 0) rows still load. */
    @Query("SELECT * FROM demo_assets WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
    fun assetsFor(profileId: Long): Flow<List<DemoAssetEntity>>

    @Query("SELECT * FROM demo_assets WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
    suspend fun assetsForOnce(profileId: Long): List<DemoAssetEntity>

    @Query("UPDATE demo_assets SET enabled = :enabled WHERE id = :assetId")
    suspend fun setAssetEnabled(assetId: Long, enabled: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: DemoAssetEntity): Long

    @Query("UPDATE demo_assets SET amountText = :amount WHERE id = :assetId")
    suspend fun updateAssetAmount(assetId: Long, amount: String)

    @Query("UPDATE demo_assets SET priceOverrideText = :price WHERE id = :assetId")
    suspend fun updateAssetPrice(assetId: Long, price: String?)

    @Query("DELETE FROM demo_assets WHERE id = :assetId")
    suspend fun deleteAsset(assetId: Long)

    @Transaction
    suspend fun replaceAssets(profileId: Long, assets: List<DemoAssetEntity>) {
        deleteAssetsFor(profileId)
        assets.forEach { insertAsset(it.copy(id = 0, profileId = profileId)) }
    }

    /** Persists a manual reordering in one transaction. */
    @Transaction
    suspend fun updateAssetOrder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updateAssetSortOrder(id, index) }
    }

    @Query("UPDATE demo_assets SET sortOrder = :sortOrder WHERE id = :assetId")
    suspend fun updateAssetSortOrder(assetId: Long, sortOrder: Int)

    @Query("DELETE FROM demo_assets WHERE profileId = :profileId")
    suspend fun deleteAssetsFor(profileId: Long)

    @Query("UPDATE demo_assets SET amountText = '0' WHERE profileId = :profileId")
    suspend fun zeroAmountsFor(profileId: Long)
}
