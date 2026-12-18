package com.novavault.wallet.core.database.data

import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.database.dao.DemoDao
import com.novavault.wallet.core.database.entity.DemoAssetEntity
import com.novavault.wallet.core.database.entity.DemoProfileEntity
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Balance Studio persistence. Everything here is simulated by definition and
 * never touches blockchain adapters or verified balances.
 */
@Singleton
class DemoRepository @Inject constructor(
    private val demoDao: DemoDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    fun profiles(): Flow<List<DemoProfileEntity>> = demoDao.profiles()

    fun activeProfile(): Flow<DemoProfileEntity?> =
        profiles().map { list -> list.firstOrNull { it.isActive } }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun activeProfileAssets(): Flow<List<DemoAssetDisplay>> =
        profiles().flatMapLatest { list ->
            val active = list.firstOrNull { it.isActive } ?: list.firstOrNull()
            if (active == null) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                demoDao.assetsFor(active.id).map { assets -> assets.map { it.toDisplay() } }
            }
        }

    suspend fun activeProfileId(): Long? = withContext(ioDispatcher) {
        demoDao.activeProfile()?.id ?: demoDao.profiles().first().firstOrNull()?.id
    }

    suspend fun ensureDefaultProfile(): Long = withContext(ioDispatcher) {
        demoDao.activeProfile()?.id ?: run {
            val id = demoDao.insertProfile(
                DemoProfileEntity(name = "My Demo Portfolio", createdAt = System.currentTimeMillis()),
            )
            demoDao.setActiveProfile(id)
            id
        }
    }

    suspend fun createProfile(name: String): Long = withContext(ioDispatcher) {
        val id = demoDao.insertProfile(DemoProfileEntity(name = name, createdAt = System.currentTimeMillis()))
        demoDao.setActiveProfile(id)
        id
    }

    suspend fun renameProfile(profileId: Long, name: String) = withContext(ioDispatcher) {
        demoDao.renameProfile(profileId, name)
    }

    suspend fun deleteProfile(profileId: Long) = withContext(ioDispatcher) {
        demoDao.deleteAssetsFor(profileId)
        demoDao.deleteProfile(profileId)
    }

    suspend fun setActiveProfile(profileId: Long) = withContext(ioDispatcher) { demoDao.setActiveProfile(profileId) }

    suspend fun assetsForOnce(profileId: Long): List<DemoAssetDisplay> = withContext(ioDispatcher) {
        demoDao.assetsForOnce(profileId).map { it.toDisplay() }
    }

    suspend fun replaceAssets(profileId: Long, displays: List<DemoAssetDisplay>) = withContext(ioDispatcher) {
        demoDao.replaceAssets(
            profileId,
            displays.mapIndexed { index, it ->
                DemoAssetEntity(
                    id = it.id,
                    profileId = profileId,
                    symbol = it.symbol,
                    name = it.name,
                    chainId = it.chainId,
                    amountText = it.amount.stripTrailingZeros().toPlainString(),
                    priceOverrideText = it.priceOverride?.stripTrailingZeros()?.toPlainString(),
                    glyph = it.glyph,
                    contractAddress = it.contractAddress,
                    decimals = it.decimals,
                    priceIsReference = it.priceIsReference,
                    logoUrl = it.logoUrl,
                    enabled = it.enabled,
                    // the staged list order is the user's chosen order; the DAO
                    // loads by (sortOrder, id) so index normalizes loss-free
                    sortOrder = index,
                )
            },
        )
    }

    /** Toggles one asset's Home visibility immediately (independent per asset). */
    suspend fun setAssetEnabled(assetId: Long, enabled: Boolean) = withContext(ioDispatcher) {
        demoDao.setAssetEnabled(assetId, enabled)
    }

    /** Persists a manual reordering: [orderedIds] is the full new order. */
    suspend fun reorderAssets(orderedIds: List<Long>) = withContext(ioDispatcher) {
        demoDao.updateAssetOrder(orderedIds)
    }

    suspend fun resetProfile(profileId: Long) = withContext(ioDispatcher) { demoDao.zeroAmountsFor(profileId) }

    private fun DemoAssetEntity.toDisplay() = DemoAssetDisplay(
        id = id,
        profileId = profileId,
        symbol = symbol,
        name = name,
        amount = runCatching { BigDecimal(amountText) }.getOrDefault(BigDecimal.ZERO),
        priceOverride = priceOverrideText?.let { runCatching { BigDecimal(it) }.getOrNull() },
        glyph = glyph,
        chainId = chainId,
        contractAddress = contractAddress,
        decimals = decimals,
        priceIsReference = priceIsReference,
        logoUrl = logoUrl,
        enabled = enabled,
        sortOrder = sortOrder,
    )
}
