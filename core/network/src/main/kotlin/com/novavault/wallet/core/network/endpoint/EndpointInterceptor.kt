package com.novavault.wallet.core.network.endpoint

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Rewrites every TRON request onto the endpoint currently configured by the user.
 * Only testnet presets or an explicitly validated custom https URL can be set.
 */
class EndpointInterceptor(
    private val endpointUrl: () -> String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val current = endpointUrl().toHttpUrlOrNull() ?: DEFAULT_URL
        val newUrl: HttpUrl = current.newBuilder()
            .encodedPath(normalizePath(request.url.encodedPath))
            .query(request.url.query)
            .build()
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }

    private fun normalizePath(path: String): String {
        val p = path.removePrefix("/")
        val base = endpointUrl().toHttpUrlOrNull()?.encodedPath ?: "/"
        return (base.removeSuffix("/") + "/" + p).ifEmpty { "/$p" }
    }

    companion object {
        val DEFAULT_URL: HttpUrl = "https://nile.trongrid.io/".toHttpUrlOrNull()!!
    }
}
