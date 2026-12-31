package com.apptrace.feature.mockstudio

import com.apptrace.feature.mockstudio.engine.UrlSiteImporter
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests covering public URL html/asset fetching in [UrlSiteImporter].
 */
class UrlSiteImporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockServer: MockWebServer
    private lateinit var importer: UrlSiteImporter

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
        importer = UrlSiteImporter()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
    }

    @Test
    fun importUrl_fetchesHtmlPageAndCreatesEntryFile() {
        val destDir = tempFolder.newFolder("url_site")
        val htmlContent = "<html><head><title>Mocked Site</title></head><body><h1>Welcome</h1></body></html>"

        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(htmlContent),
        )

        val baseUrl = mockServer.url("/").toString()
        val report = importer.importUrl(baseUrl, destDir)

        assertTrue(report.succeeded)
        assertEquals("index.html", report.entryFile)
        val entryFile = File(destDir, "index.html")
        assertTrue(entryFile.exists())
        assertTrue(entryFile.readText().contains("Welcome"))
    }
}
