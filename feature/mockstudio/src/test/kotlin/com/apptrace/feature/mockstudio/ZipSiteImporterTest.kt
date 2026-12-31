package com.apptrace.feature.mockstudio

import com.apptrace.feature.mockstudio.engine.ZipSiteImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Unit tests covering zip-slip security and extraction logic in [ZipSiteImporter].
 */
class ZipSiteImporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun importFromStream_extractsValidZipContent() {
        val destDir = tempFolder.newFolder("site_dest")
        val zipBytes = createZipBytes(
            entries = mapOf(
                "index.html" to "<html><body>Hello</body></html>",
                "css/style.css" to "body { color: red; }",
            ),
        )

        val report = ZipSiteImporter.importFromStream(
            inputStream = ByteArrayInputStream(zipBytes),
            destinationDir = destDir,
            sourceLabel = "test.zip",
        )

        assertTrue(report.succeeded)
        assertEquals("index.html", report.entryFile)
        assertTrue(File(destDir, "index.html").exists())
        assertTrue(File(destDir, "css/style.css").exists())
    }

    @Test
    fun importFromStream_blocksZipSlipMaliciousPath() {
        val destDir = tempFolder.newFolder("site_zip_slip")
        val zipBytes = createZipBytes(
            entries = mapOf(
                "../outside.txt" to "hacked",
                "index.html" to "<html>OK</html>",
            ),
        )

        val report = ZipSiteImporter.importFromStream(
            inputStream = ByteArrayInputStream(zipBytes),
            destinationDir = destDir,
            sourceLabel = "malicious.zip",
        )

        assertTrue(report.succeeded)
        assertFalse(File(destDir.parentFile, "outside.txt").exists())
    }

    private fun createZipBytes(entries: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (path, content) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
