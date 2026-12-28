package com.apptrace.feature.curl.ui

import com.apptrace.core.network.CurlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurlHelpersTest {

    @Test
    fun parserAcceptsHttpAndHttpsCommandsAndRejectsInvalidUrls() {
        assertNull(CurlParser.parse(raw = ""))
        assertNull(CurlParser.parse(raw = "   "))
        assertNull(CurlParser.parse(raw = "curl ftp://example.com"))
        assertEquals(
            "http://localhost:8080/health",
            CurlParser.parse(raw = "curl http://localhost:8080/health")?.url,
        )
        assertEquals(
            "https://api.example.com/v1/users",
            CurlParser.parse(raw = "curl https://api.example.com/v1/users")?.url,
        )
    }

    @Test
    fun parserTrimsHeadersAndPreservesColons() {
        val parsed = CurlParser.parse(
            raw = """
                curl https://api.example.com/users \\
                  -H 'Authorization: Bearer abc:def' \\
                  -H 'Accept : application/json'
            """.trimIndent(),
        )

        assertEquals("Bearer abc:def", parsed?.headers?.get("Authorization"))
        assertEquals("application/json", parsed?.headers?.get("Accept"))
    }
}
