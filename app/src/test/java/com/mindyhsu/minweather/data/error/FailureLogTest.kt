package com.mindyhsu.minweather.data.error

import com.mindyhsu.minweather.data.remote.dto.LocationInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class FailureLogTest {

    @Test
    fun `being offline is not reported`() {
        assertNull(UnknownHostException().toReportable())
    }

    @Test
    fun `a request that times out is not reported`() {
        assertNull(SocketTimeoutException().toReportable())
    }

    @Test
    fun `a cancelled request is not reported`() {
        assertNull(CancellationException().toReportable())
    }

    @Test
    fun `a rejected API key is reported`() {
        val error = httpError(401)

        assertSame(error, error.toReportable())
    }

    @Test
    fun `going over the API call limit is reported`() {
        val error = httpError(429)

        assertSame(error, error.toReportable())
    }

    @Test
    fun `a server error is reported`() {
        val error = httpError(500)

        assertSame(error, error.toReportable())
    }

    @Test
    fun `an unreadable response is reported without its content`() {
        val error = unreadableResponse()

        val reportable = error.toReportable()!!

        assertTrue(reportable is UnreadableResponseException)
        assertFalse(reportable.toString().contains("Taipei"))
        assertNull(reportable.cause)
    }

    @Test
    fun `an unreadable response is reported where it happened`() {
        val error = unreadableResponse()

        val reportable = error.toReportable()!!

        assertArrayEquals(error.stackTrace, reportable.stackTrace)
    }

    @Test
    fun `an unexpected error is reported as it is`() {
        val error = IllegalStateException()

        assertSame(error, error.toReportable())
    }

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    private fun unreadableResponse(): SerializationException = try {
        Json.decodeFromString<LocationInfo>("""{"name":"Taipei","lat":"north","lon":121.56}""")
        throw AssertionError("expected the response to be unreadable")
    } catch (e: SerializationException) {
        e
    }
}
