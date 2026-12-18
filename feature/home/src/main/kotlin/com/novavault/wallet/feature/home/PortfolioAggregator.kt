package com.novavault.wallet.feature.home

import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.util.MoneyMath
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import java.math.BigDecimal

/**
 * Result of combining verified blockchain data with the user's Balance Studio
 * portfolio. The two origins are summed for the headline figure but never lose
 * their provenance: [verifiedUsd] and [simulatedUsd] stay separate so the UI
 * can explain exactly what the total is made of.
 */
data class AggregatedPortfolio(
    /** USD reference value of verified on-chain balances (priced entries only). */
    val verifiedUsd: BigDecimal,
    /** USD value of the user-configured Balance Studio portfolio. */
    val simulatedUsd: BigDecimal,
) {
    /** Verified + simulated; this is the combined Home headline value. */
    val combinedUsd: BigDecimal get() = verifiedUsd + simulatedUsd

    /** True when at least one Balance Studio asset adds value to the total. */
    val hasSimulatedContribution: Boolean get() = simulatedUsd > BigDecimal.ZERO
}

/**
 * Pure arithmetic for the Home dashboard. Verified balances and demo assets
 * are kept logically separate internally; only the presented total combines
 * them, and every number stays explainable.
 */
object PortfolioAggregator {

    /**
     * @param verified verified on-chain balance snapshots for the active network.
     * @param demo persisted Balance Studio assets; hidden (disabled) rows are
     *   excluded from both the visible list and the total, so the headline
     *   always reflects exactly what the user sees and configured.
     * @param priceBySymbol USD reference prices keyed by symbol (upper-cased).
     *   Entries without a price simply contribute nothing - a price is never
     *   invented.
     */
    fun combine(
        verified: List<BalanceSnapshot>,
        demo: List<DemoAssetDisplay>,
        priceBySymbol: Map<String, Double>,
    ): AggregatedPortfolio {
        val verifiedUsd = verified.fold(BigDecimal.ZERO) { acc, snapshot ->
            val price = snapshot.asset.symbol.uppercase().let { priceBySymbol[it] } ?: return@fold acc
            acc + snapshot.normalizedAmount.multiply(BigDecimal.valueOf(price))
        }
        val simulatedUsd = MoneyMath.portfolioTotal(
            demo.filter { it.enabled }.map { it.amount to (it.priceOverride ?: BigDecimal.ZERO) },
        )
        return AggregatedPortfolio(
            verifiedUsd = verifiedUsd,
            simulatedUsd = simulatedUsd,
        )
    }

    /** Visible Balance Studio rows: only assets the user explicitly enabled. */
    fun visibleDemoAssets(demo: List<DemoAssetDisplay>): List<DemoAssetDisplay> =
        demo.filter { it.enabled }.sortedBy { it.sortOrder }
}
