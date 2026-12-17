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

/** Balance Studio profile. */
@Entity(tableName = "demo_profiles")
data class DemoProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val isActive: Boolean = false,
)

/** Simulated asset inside a demo profile. Fictional on purpose. */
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
)

/** Local cache of transaction fetches, so lists render instantly and honestly labelled. */
@Entity(tableName = "transaction_cache")
data class TransactionCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val payloadJson: String,
    val fetchedAt: Long,
)
