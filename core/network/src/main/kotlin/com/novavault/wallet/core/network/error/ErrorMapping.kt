package com.novavault.wallet.core.network.error

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.network.endpoint.MainnetWriteBlockedException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException

/** Maps transport/serialization failures onto typed [AppError]s. */
fun Throwable.toAppError(): AppError = when (this) {
    is MainnetWriteBlockedException -> AppError.Network(
        code = null,
        message = "Mainnet is read-only: this operation can never be executed.",
    )
    is SocketTimeoutException -> AppError.Timeout
    is ConnectException -> AppError.Network(code = null, message = localizedMessage)
    is HttpException -> AppError.Network(code = code(), message = message())
    is SerializationException -> AppError.Parsing
    is IOException -> AppError.Network(code = null, message = localizedMessage)
    else -> AppError.Unknown(message = message, cause = this)
}
