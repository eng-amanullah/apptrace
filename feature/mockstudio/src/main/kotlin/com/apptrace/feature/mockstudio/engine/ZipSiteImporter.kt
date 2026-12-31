package com.apptrace.feature.mockstudio.engine

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.mockstudio.model.MockSiteImportReport
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Safely extracts static website ZIP bundles into an isolated project directory.
 * Strictly guards against zip-slip path traversal, excessive entry counts, oversized
 * payloads, and disallowed executable file types. Never executes extracted scripts.
 */
object ZipSiteImporter {

    private val allowedExtensions = setOf(
        "html", "htm", "css", "js", "mjs", "json", "svg",
        "png", "jpg", "jpeg", "webp", "gif", "ico",
        "woff", "woff2", "ttf", "txt", "xml", "map",
    )

    private val localRefRegex = Regex(pattern = """(?:src|href)\s*=\s*["']([^"':#]+)["']""", option = RegexOption.IGNORE_CASE)

    fun importFromStream(
        inputStream: InputStream,
        destinationDir: File,
        sourceLabel: String = "bundle.zip",
        maxEntries: Int = AppTraceConstants.MOCK_STUDIO_MAX_ZIP_ENTRIES,
        maxTotalBytes: Long = AppTraceConstants.MOCK_STUDIO_MAX_ZIP_UNCOMPRESSED_BYTES,
    ): MockSiteImportReport {
        val canonicalDest = destinationDir.apply { mkdirs() }.canonicalFile
        val canonicalPrefix = canonicalDest.path + File.separator
        val imported = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        var totalBytes = 0L
        var entryCount = 0

        return runCatching {
            ZipInputStream(inputStream).use { zis ->
                val buffer = ByteArray(size = 8_192)
                var entry = zis.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > maxEntries) {
                        return MockSiteImportReport(
                            source = sourceLabel,
                            importedFiles = imported,
                            skippedFiles = skipped,
                            totalBytes = totalBytes,
                            succeeded = false,
                            errorMessage = "ZIP exceeds max entry limit ($maxEntries).",
                        )
                    }
                    val entryName = entry.name.replace('\\', '/')
                    if (!entry.isDirectory) {
                        val targetFile = File(canonicalDest, entryName).canonicalFile
                        if (!targetFile.path.startsWith(canonicalPrefix)) {
                            skipped.add("BLOCKED_PATH_TRAVERSAL: $entryName")
                        } else {
                            val ext = targetFile.extension.lowercase(Locale.US)
                            if (ext !in allowedExtensions) {
                                skipped.add("DISALLOWED_EXT: $entryName")
                            } else {
                                targetFile.parentFile?.mkdirs()
                                var entryBytes = 0L
                                FileOutputStream(targetFile).use { out ->
                                    while (true) {
                                        val read = zis.read(buffer)
                                        if (read <= 0) break
                                        entryBytes += read
                                        totalBytes += read
                                        if (entryBytes > AppTraceConstants.MOCK_STUDIO_MAX_ASSET_BYTES ||
                                            totalBytes > maxTotalBytes
                                        ) {
                                            return MockSiteImportReport(
                                                source = sourceLabel,
                                                importedFiles = imported,
                                                skippedFiles = skipped,
                                                totalBytes = totalBytes,
                                                succeeded = false,
                                                errorMessage = "ZIP exceeded maximum allowed uncompressed size.",
                                            )
                                        }
                                        out.write(buffer, 0, read)
                                    }
                                }
                                imported.add(entryName)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val entryFile = detectEntryHtml(imported)
            if (entryFile == null) {
                return MockSiteImportReport(
                    source = sourceLabel,
                    importedFiles = imported,
                    skippedFiles = skipped,
                    totalBytes = totalBytes,
                    succeeded = false,
                    errorMessage = "No HTML entry file (e.g., index.html) found in archive.",
                )
            }
            val missingRefs = findMissingLocalReferences(canonicalDest, entryFile)
            MockSiteImportReport(
                source = sourceLabel,
                entryFile = entryFile,
                importedFiles = imported,
                skippedFiles = skipped,
                missingReferences = missingRefs,
                totalBytes = totalBytes,
                succeeded = true,
                limitations = listOf("Static archive only. Server-side rendering and remote APIs require Mock API rules."),
            )
        }.getOrElse { err ->
            MockSiteImportReport(
                source = sourceLabel,
                importedFiles = imported,
                skippedFiles = skipped,
                totalBytes = totalBytes,
                succeeded = false,
                errorMessage = "ZIP import failed: ${err.message ?: "unknown error"}",
            )
        }
    }

    internal fun detectEntryHtml(paths: List<String>): String? {
        val exactRoot = paths.firstOrNull { it.equals("index.html", ignoreCase = true) }
        if (exactRoot != null) return exactRoot
        val nestedIndex = paths.filter { it.endsWith("/index.html", ignoreCase = true) }.minByOrNull { it.length }
        if (nestedIndex != null) return nestedIndex
        return paths.firstOrNull {
            val lower = it.lowercase(Locale.US)
            lower.endsWith(".html") || lower.endsWith(".htm")
        }
    }

    private fun findMissingLocalReferences(rootDir: File, entryFile: String): List<String> {
        val file = File(rootDir, entryFile)
        if (!file.exists()) return emptyList()
        val html = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        val baseDir = file.parentFile ?: rootDir
        return localRefRegex.findAll(html)
            .map { it.groupValues[1].substringBefore('?').trim() }
            .filter { it.isNotBlank() && !it.startsWith("//") && !it.startsWith("/") }
            .distinct()
            .filter { ref -> !File(baseDir, ref).exists() }
            .toList()
    }
}
