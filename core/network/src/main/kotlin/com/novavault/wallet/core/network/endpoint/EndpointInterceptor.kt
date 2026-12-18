package com.novavault.wallet.core.network.endpoint

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Rewrites every TRON request onto the endpoint of the currently active network.
 * The base URL is read once per request so a network switch mid-flight stays
 * consistent. Only preset networks or an explicitly validated custom https URL
 * can be set; mainnet is reachable exclusively through the read-only preset.
 */
class EndpointInterceptor(
    private val endpointUrl: () -> String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val current: HttpUrl = endpointUrl().toHttpUrlOrNull() ?: DEFAULT_URL
        val path = normalizePath(request.url.encodedPath, current.encodedPath)
        val newUrl = current.newBuilder()
            .encodedPath(path)
            .query(request.url.query)
            .build()
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }

    private fun normalizePath(path: String, basePath: String): String {
        val p = path.removePrefix("/")
        val base = basePath.removeSuffix("/")
        return (base + "/" + p).ifEmpty { "/$p" }
    }

    companion object {
        val DEFAULT_URL: HttpUrl = "https://nile.trongrid.io/".toHttpUrlOrNull()!!
    }
}
