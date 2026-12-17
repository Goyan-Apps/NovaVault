package com.novavault.wallet.feature.balancestudio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import com.novavault.wallet.feature.balancestudio.logic.BalanceCalculator
import com.novavault.wallet.feature.balancestudio.logic.DemoAssetCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import javax.inject.Inject

data class StagedAsset(
    val dbId: Long,
    val symbol: String,
    val name: String,
    val glyph: String,
    val amountText: String,
    val priceText: String,
) {
    val amount: BigDecimal? get() = BalanceCalculator.parseAmount(amountText)
    val price: BigDecimal? get() = BalanceCalculator.parseAmount(priceText)
}

data class BalanceStudioUiState(
    val loading: Boolean = true,
    val profiles: List<ProfileChip> = emptyList(),
    val activeProfileId: Long? = null,
    val staged: List<StagedAsset> = emptyList(),
    val stagedTotalText: String? = null,
    val persistedTotalText: String? = null,
    val dirty: Boolean = false,
    val amountError: Boolean = false,
    val applying: Boolean = false,
) {
    data class ProfileChip(val id: Long, val name: String, val isActive: Boolean)
}

/**
 * Balance Studio. Every value edited here is SIMULATED. Applying writes to the
 * local demo store only; verified blockchain data is never touched.
 */
@HiltViewModel
class BalanceStudioViewModel @Inject constructor(
    private val demoRepository: DemoRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _state = MutableStateFlow(BalanceStudioUiState())
    val state: StateFlow<BalanceStudioUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.ensureDefaultProfile()
            reload()
        }
    }

    fun reload() {
        viewModelScope.launch(ioDispatcher) {
            val activeId = demoRepository.activeProfileId()
            val profileList = demoRepository.profiles().first()
            val assets = if (activeId != null) demoRepository.assetsForOnce(activeId) else emptyList()
            val staged = assets.map {
                StagedAsset(
                    dbId = it.id,
                    symbol = it.symbol,
                    name = it.name,
                    glyph = it.glyph,
                    amountText = it.amount.stripTrailingZeros().toPlainString(),
                    priceText = it.priceOverride?.stripTrailingZeros()?.toPlainString() ?: "",
                )
            }
            val persistedTotal = BalanceCalculator.total(assets.map { it.amount to it.priceOverride })
            _state.update {
                it.copy(
                    loading = false,
                    profiles = profileList.map { p -> BalanceStudioUiState.ProfileChip(p.id, p.name, p.id == activeId) },
                    activeProfileId = activeId,
                    staged = staged,
                    stagedTotalText = formatTotal(staged),
                    persistedTotalText = com.novavault.wallet.core.common.util.Format.usd(persistedTotal),
                    dirty = false,
                    amountError = false,
                )
            }
        }
    }

    private fun formatTotal(staged: List<StagedAsset>): String =
        com.novavault.wallet.core.common.util.Format.usd(BalanceCalculator.total(staged.map { it.amount to it.price }))

    fun updateAmount(symbol: String, text: String) {
        _state.update {
            it.copy(
                staged = it.staged.map { a -> if (a.symbol == symbol) a.copy(amountText = text) else a },
                stagedTotalText = formatTotal(it.staged),
                dirty = true,
                amountError = false,
            )
        }
    }

    fun updatePrice(symbol: String, text: String) {
        _state.update {
            it.copy(
                staged = it.staged.map { a -> if (a.symbol == symbol) a.copy(priceText = text) else a },
                stagedTotalText = formatTotal(it.staged),
                dirty = true,
            )
        }
    }

    fun addAsset(preset: DemoAssetCatalog.Preset) {
        _state.update {
            if (it.staged.any { a -> a.symbol == preset.symbol }) it else it.copy(
                staged = it.staged + StagedAsset(0, preset.symbol, preset.name, preset.glyph, "0", ""),
                dirty = true,
            )
        }
    }

    fun removeAsset(symbol: String) {
        _state.update {
            it.copy(staged = it.staged.filterNot { a -> a.symbol == symbol }, dirty = true)
        }
    }

    fun apply() {
        val current = _state.value
        val profileId = current.activeProfileId ?: return
        val invalid = current.staged.any { !BalanceCalculator.isValidAmount(it.amountText) }
        if (invalid) {
            _state.update { it.copy(amountError = true) }
            return
        }
        viewModelScope.launch(ioDispatcher) {
            _state.update { it.copy(applying = true) }
            val displays = current.staged.map {
                DemoAssetDisplay(
                    id = it.dbId,
                    profileId = profileId,
                    symbol = it.symbol,
                    name = it.name,
                    amount = it.amount ?: BigDecimal.ZERO,
                    priceOverride = it.price,
                    glyph = it.glyph,
                    chainId = "demo",
                    contractAddress = null,
                )
            }
            demoRepository.replaceAssets(profileId, displays)
            withContext(ioDispatcher) { reload() }
        }
    }

    fun resetProfile() {
        val profileId = _state.value.activeProfileId ?: return
        viewModelScope.launch(ioDispatcher) {
            demoRepository.resetProfile(profileId)
            reload()
        }
    }

    fun discard() {
        reload()
    }

    fun createProfile(name: String) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.createProfile(name)
            reload()
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.setActiveProfile(profileId)
            reload()
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.deleteProfile(profileId)
            reload()
        }
    }
}
