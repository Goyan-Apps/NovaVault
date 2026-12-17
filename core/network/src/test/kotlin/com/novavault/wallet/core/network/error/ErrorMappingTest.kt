package com.novavault.wallet.core.network.error

import com.novavault.wallet.core.common.error.AppError
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import retrofit2.HttpException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

class ErrorMappingTest {

    @Test
    fun mapsTimeout() {
        val e = SocketTimeoutException("timed out")
        assertEquals(AppError.Timeout, e.toAppError())
    }

    @Test
    fun mapsHttpExceptionWithCode() {
        val response = Response.error<Any>(
            429,
            """{"status":{"error_code":429,"error_message":"You've exceeded the Rate Limit."}}""".toResponseBody("application/json".toMediaType()),
        )
        val error = HttpException(response).toAppError()
        assertTrue(error is AppError.Network)
        assertEquals(429, (error as AppError.Network).code)
        assertTrue(error.userMessage().contains("Rate limited"))
    }

    @Test
    fun mapsIoException() {
        val error = IOException("connection reset").toAppError()
        assertTrue(error is AppError.Network)
    }

    @Test
    fun mapsSerializationFailure() {
        val error = SerializationException("Unexpected JSON token").toAppError()
        assertEquals(AppError.Parsing, error)
        assertTrue(error.userMessage().contains("unexpected data", ignoreCase = true))
    }
}
