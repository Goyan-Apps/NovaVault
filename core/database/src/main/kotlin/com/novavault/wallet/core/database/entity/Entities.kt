package com.novavault.wallet.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A wallet profile. One profile owns one seed; accounts are derived from it. */
@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val backedUp: Boolean = false,
    val mnemonicStrengthBits: Int = 128,
)

/** A derived account (m/44'/195'/account'/0/index) for a wallet on a chain. */
@Entity(
    tableName = "accounts",
    indices = [Index("walletId")],
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletId: Long,
    val chainId: String,
    val accountIndex: Int,
    val addressIndex: Int,
    val address: String,
    val label: String,
    val createdAt: Long,
)

/**
 * Encrypted recovery phrase. Stored locally only, AES-256-GCM via Android Keystore.
 * Never leaves the device; backups via cloud are disabled for the whole app.
 */
@Entity(tableName = "seed_vault")
data class SeedVaultEntity(
    @PrimaryKey val walletId: Long,
    val algo: String,
    val ivBase64: String,
    val ciphertextBase64: String,
    val createdAt: Long,
)

/** Balance Studio profile. Simulated data only. */
@Entity(tableName = "demo_profiles")
data class DemoProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val isActive: Boolean = false,
)

/**
 * Simulated asset inside a demo profile.
 *
 * `contractAddress != null` marks a REAL TRON token identity taken from the
 * verified catalog; the quantity and price remain simulated either way.
 * Legacy fictional demo entries keep a null contract address.
 */
@Entity(
    tableName = "demo_assets",
    indices = [Index("profileId")],
)
data class DemoAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val symbol: String,
    val name: String,
    val chainId: String,
    val amountText: String,
    val priceOverrideText: String?,
    val glyph: String,
    val contractAddress: String?,
    val decimals: Int = 6,
    val priceIsReference: Boolean = false,
    val logoUrl: String? = null,
    /** User-controlled visibility on the Home token list (independent per asset). */
    val enabled: Boolean = true,
    /** Manual ordering inside the token list; smaller values sort first. */
    val sortOrder: Int = 0,
)

/**
 * Local cache of transaction fetches, keyed by network AND address so data can
 * never leak across networks. Rows are labelled cache-only and revalidated
 * against the live endpoint on refresh.
 */
@Entity(
    tableName = "transaction_cache",
    indices = [Index(value = ["networkId", "address"], unique = true)],
)
data class TransactionCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val networkId: String,
    val address: String,
    val payloadJson: String,
    val fetchedAt: Long,
)

/**
 * One entry of the TRON Mainnet token catalog. Seed rows ship with the app and
 * were verified against live provider data; dynamic rows are fetched from the
 * Tronscan directory and marked [verified] = false until they match the seed.
 */
@Entity(tableName = "token_catalog")
data class TokenCatalogEntity(
    @PrimaryKey val contract: String,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val logoUrl: String?,
    val verified: Boolean,
    val stablecoin: Boolean,
    val holdersCount: Long?,
    val updatedAt: Long,
    val source: String,
)
