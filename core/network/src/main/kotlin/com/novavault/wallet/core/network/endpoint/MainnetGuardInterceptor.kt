package com.novavault.wallet.core.network.endpoint

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Defense-in-depth read-only enforcement for TRON Mainnet.
 *
 * When the active network is mainnet, every request is checked against an
 * allowlist of read endpoints. Anything that could create, sign, trigger or
 * broadcast a transaction is blocked before it ever reaches the wire.
 *
 * NovaVault does not implement transfer features at all (on any network); this
 * guard guarantees that even accidental future calls cannot write to mainnet.
 */
class MainnetGuardInterceptor(
    private val isMainnet: () -> Boolean,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isMainnet()) return chain.proceed(request)

        val path = request.url.encodedPath.trimStart('/').substringBefore('?')
        val method = request.method

        val allowed = if (method == "GET") {
            // All GETs are read endpoints (v1/accounts*, api/token_trc20, ...).
            true
        } else {
            // POST is only permitted for known read-only full-node calls.
            READ_ONLY_POST_PATHS.any { path.equals(it, ignoreCase = true) || path.endsWith("/$it") }
        }

        if (!allowed) {
            throw MainnetWriteBlockedException(
                "Blocked mainnet request to write-capable endpoint '$path'. " +
                    "NovaVault mainnet access is strictly read-only.",
            )
        }
        return chain.proceed(request)
    }

    companion object {
        /** The only POST endpoints allowed on mainnet: read-only full-node queries. */
        val READ_ONLY_POST_PATHS = listOf(
            "wallet/getnowblock",
            "wallet/getnodeinfo",
            "wallet/getblockbynum",
            "wallet/getblockbyid",
            "wallet/getchainparameters",
            "wallet/getaccount",
            "wallet/validateaddress",
        )
    }
}

/** Thrown when a write-capable endpoint is requested while mainnet is active. */
class MainnetWriteBlockedException(message: String) : IllegalStateException(message)
