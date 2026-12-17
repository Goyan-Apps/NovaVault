package com.novavault.wallet.core.security.util

/**
 * Compile-time documentation of the logging policy. The codebase must never log:
 *  - recovery phrases or their fragments
 *  - seeds, private keys or ciphertext payloads
 *  - full addresses at INFO level or above
 * Any accidental Log.* call containing these will fail review; CI grep for
 * sensitive patterns is documented in the README.
 */
object SecurityAssertions {
    const val NEVER_LOG_SECRET_PREFIX = "do not log secrets"
}
