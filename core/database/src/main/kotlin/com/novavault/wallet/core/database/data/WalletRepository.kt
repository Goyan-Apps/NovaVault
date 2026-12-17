package com.novavault.wallet.core.database.data

import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.database.dao.WalletDao
import com.novavault.wallet.core.database.dao.WalletWithAccounts
import com.novavault.wallet.core.database.entity.AccountEntity
import com.novavault.wallet.core.database.entity.SeedVaultEntity
import com.novavault.wallet.core.database.entity.WalletEntity
import com.novavault.wallet.core.security.crypto.TextCipher
import com.novavault.wallet.core.security.crypto.TronKeyDerivation
import com.novavault.wallet.core.security.crypto.MnemonicService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class AccountUi(
    val id: Long,
    val address: String,
    val label: String,
    val accountIndex: Int,
)

data class WalletProfileUi(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val backedUp: Boolean,
    val accounts: List<AccountUi>,
    val isActive: Boolean,
)

data class CreatedWallet(
    val walletId: Long,
    val name: String,
    val tronAddress: String,
    val mnemonic: String,
)

/**
 * Wallet profile management. Secrets stay on device: mnemonics are encrypted
 * with the Android Keystore before touching Room and are decrypted only in
 * memory for display/import flows. Nothing here ever logs or transmits secrets.
 */
@Singleton
open class WalletRepository @Inject constructor(
    private val walletDao: WalletDao,
    private val cipher: TextCipher,
    private val mnemonicService: MnemonicService,
    private val preferences: UserPreferencesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    fun wallets(): Flow<List<WalletProfileUi>> =
        combine(walletDao.wallets(), preferences.preferences) { list, prefs ->
            list.map { it.toUi(isActive = prefs.activeWalletId == it.wallet.id) }
        }

    fun hasWallets(): Flow<Boolean> = wallets().map { it.isNotEmpty() }

    suspend fun activeWallet(): WalletProfileUi? =
        wallets().firstOrNull()?.let { list -> list.firstOrNull { it.isActive } ?: list.firstOrNull() }

    open suspend fun createWallet(name: String, strengthBits: Int = 128): DataResult<CreatedWallet> =
        withContext(ioDispatcher) {
            try {
                val mnemonic = mnemonicService.generate(strengthBits)
                storeWallet(name, mnemonic, strengthBits)
            } catch (t: Throwable) {
                DataResult.Failure(AppError.Unknown("Could not create the wallet", t))
            }
        }

    suspend fun importWallet(name: String, mnemonic: String): DataResult<CreatedWallet> =
        withContext(ioDispatcher) {
            val validation = mnemonicService.validate(mnemonic)
            if (!validation.valid) {
                DataResult.Failure(AppError.Unknown("Recovery phrase is not valid (${validation.errorKind})"))
            } else {
                try {
                    storeWallet(name, mnemonic.normalizeMnemonic(), strengthBitsFor(mnemonic.normalizeMnemonic()))
                } catch (t: Throwable) {
                    DataResult.Failure(AppError.Unknown("Could not import the wallet", t))
                }
            }
        }

    /** Decrypts the recovery phrase for display. Returns failure when absent. */
    suspend fun revealMnemonic(walletId: Long): DataResult<String> = withContext(ioDispatcher) {
        val seed = walletDao.getSeed(walletId)
            ?: return@withContext DataResult.Failure(AppError.NotFound)
        try {
            DataResult.Success(cipher.decrypt(seedAlias(walletId), toPayload(seed)))
        } catch (t: Throwable) {
            DataResult.Failure(AppError.Unknown("Decryption failed", t))
        }
    }

    suspend fun addAccount(walletId: Long): DataResult<AccountUi> = withContext(ioDispatcher) {
        try {
            val seedEntity = walletDao.getSeed(walletId) ?: return@withContext DataResult.Failure(AppError.NotFound)
            val mnemonic = cipher.decrypt(seedAlias(walletId), toPayload(seedEntity))
            val seed = mnemonicService.toSeed(mnemonic)
            val nextIndex = (walletDao.maxAccountIndex(walletId, CHAIN_TRON) ?: -1) + 1
            val address = TronKeyDerivation.addressFromSeed(seed, accountIndex = nextIndex)
            val id = walletDao.insertAccount(
                AccountEntity(
                    walletId = walletId,
                    chainId = CHAIN_TRON,
                    accountIndex = nextIndex,
                    addressIndex = 0,
                    address = address,
                    label = "Account ${nextIndex + 1}",
                    createdAt = System.currentTimeMillis(),
                ),
            )
            DataResult.Success(AccountUi(id, address, "Account ${nextIndex + 1}", nextIndex))
        } catch (t: Throwable) {
            DataResult.Failure(AppError.Unknown("Could not derive the next account", t))
        }
    }

    suspend fun renameWallet(walletId: Long, name: String) = walletDao.renameWallet(walletId, name.trim().ifEmpty { "Wallet" })

    suspend fun setBackedUp(walletId: Long, backedUp: Boolean) = walletDao.setBackedUp(walletId, backedUp)

    suspend fun setActive(walletId: Long) = preferences.setActiveWalletId(walletId)

    suspend fun deleteWallet(walletId: Long) = withContext(ioDispatcher) {
        walletDao.deleteAccountsFor(walletId)
        walletDao.deleteSeedFor(walletId)
        walletDao.deleteWallet(walletId)
        val remaining = walletDao.wallets().first()
        preferences.setActiveWalletId(remaining.firstOrNull()?.wallet?.id)
    }

    private suspend fun storeWallet(name: String, mnemonic: String, strengthBits: Int): DataResult<CreatedWallet> {
        val seed = mnemonicService.toSeed(mnemonic)
        val address = TronKeyDerivation.addressFromSeed(seed)
        val now = System.currentTimeMillis()
        val walletId = walletDao.insertWallet(
            WalletEntity(name = name.trim().ifEmpty { "Wallet" }, createdAt = now, mnemonicStrengthBits = strengthBits),
        )
        walletDao.insertAccount(
            AccountEntity(
                walletId = walletId,
                chainId = CHAIN_TRON,
                accountIndex = 0,
                addressIndex = 0,
                address = address,
                label = "Account 1",
                createdAt = now,
            ),
        )
        val payload = cipher.encrypt(seedAlias(walletId), mnemonic)
        walletDao.insertSeed(
            SeedVaultEntity(
                walletId = walletId,
                algo = "AES/GCM/NoPadding",
                ivBase64 = payload.ivBase64,
                ciphertextBase64 = payload.ciphertextBase64,
                createdAt = now,
            ),
        )
        preferences.setActiveWalletId(walletId)
        return DataResult.Success(CreatedWallet(walletId, name, address, mnemonic))
    }

    private fun WalletWithAccounts.toUi(isActive: Boolean): WalletProfileUi = WalletProfileUi(
        id = wallet.id,
        name = wallet.name,
        createdAt = wallet.createdAt,
        backedUp = wallet.backedUp,
        isActive = isActive,
        accounts = accounts.sortedBy { it.accountIndex }.map {
            AccountUi(id = it.id, address = it.address, label = it.label, accountIndex = it.accountIndex)
        },
    )

    private fun strengthBitsFor(mnemonic: String): Int =
        mnemonic.split(Regex("\\s+")).size * 11 - 11 // entropy bits for BIP39 lengths

    private fun toPayload(seed: SeedVaultEntity) =
        com.novavault.wallet.core.security.crypto.EncryptedPayload(seed.ivBase64, seed.ciphertextBase64)

    private fun String.normalizeMnemonic(): String =
        trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    private companion object {
        const val CHAIN_TRON = "tron"
        fun seedAlias(walletId: Long) = "novavault_seed_$walletId"
    }
}
