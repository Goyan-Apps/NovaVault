package com.novavault.wallet.core.common.error

/** Errors are typed so screens can render precise, honest failure states. */
sealed interface AppError {
    /** HTTP-level failure (4xx/5xx or non-JSON error envelope). */
    data class Network(val code: Int?, val message: String?) : AppError

    /** Request never completed in time. */
    data object Timeout : AppError

    /** Response arrived but could not be understood. */
    data object Parsing : AppError

    /** Endpoint answered that the resource does not exist. */
    data object NotFound : AppError

    /** The chain/network is declared but has no adapter in this version. */
    data object NotAvailable : AppError

    /** Anything else. */
    data class Unknown(val message: String?, val cause: Throwable? = null) : AppError

    /** Short human message used by error states; full details stay in debug logs only. */
    fun userMessage(): String = when (this) {
        is Network -> when {
            code == 429 -> "Rate limited by the data provider. Please retry in a moment."
            code in 500..599 -> "Provider server error ($code). Please retry."
            code == null && !message.isNullOrBlank() -> message
            else -> "Network error${code?.let { " ($it)" } ?: ""}. Please retry."
        }
        Timeout -> "The request timed out. Please retry."
        Parsing -> "Received unexpected data from the provider."
        NotFound -> "Not found on this network."
        NotAvailable -> "This network is not available in this version yet."
        is Unknown -> message ?: "Something went wrong. Please retry."
    }
}

sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Failure(val error: AppError) : DataResult<Nothing>

    companion object {
        fun <T> success(data: T): DataResult<T> = Success(data)
        fun failure(error: AppError): DataResult<Nothing> = Failure(error)
    }
}

inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data))
    is DataResult.Failure -> this
}

inline fun <T> DataResult<T>.onSuccess(block: (T) -> Unit): DataResult<T> {
    if (this is DataResult.Success) block(data)
    return this
}

inline fun <T> DataResult<T>.onFailure(block: (AppError) -> Unit): DataResult<T> {
    if (this is DataResult.Failure) block(error)
    return this
}

fun <T> DataResult<T>.getOrNull(): T? = (this as? DataResult.Success)?.data
