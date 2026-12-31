package com.apptrace.feature.mockstudio.engine

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.mockstudio.model.MockSiteImportReport
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Best-effort static snapshot importer for reachable public URLs.
 * Never bypasses authentication, CAPTCHA, paywalls, or anti-bot restrictions.
 */
class UrlSiteImporter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(AppTraceConstants.MOCK_STUDIO_URL_IMPORT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(AppTraceConstants.MOCK_STUDIO_URL_IMPORT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val cssRegex = Regex(pattern = """<link[^>]+rel=["']stylesheet["'][^>]+href=["']([^"']+)["']""", option = RegexOption.IGNORE_CASE)
    private val scriptRegex = Regex(pattern = """<script[^>]+src=["']([^"']+)["']""", option = RegexOption.IGNORE_CASE)

    fun importUrl(rawUrl: String, destinationDir: File, maxAssets: Int = 12): MockSiteImportReport {
        val trimmed = rawUrl.trim()
        val parsed = trimmed.toHttpUrlOrNull()
        if (parsed == null || (parsed.scheme != "http" && parsed.scheme != "https")) {
            return MockSiteImportReport(
                source = trimmed,
                succeeded = false,
                errorMessage = "Enter a valid http:// or https:// URL.",
            )
        }
        destinationDir.mkdirs()
        val imported = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val spaHints = mutableListOf<String>()
        var totalBytes = 0L

        return runCatching {
            val htmlResp = client.newCall(Request.Builder().url(parsed).get().build()).execute()
            htmlResp.use { resp ->
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        401, 403 -> "Site denied access (auth / anti-bot / WAF). App Trace will not bypass restrictions."
                        429 -> "Rate limited (HTTP 429)."
                        else -> "Remote server returned HTTP ${resp.code}."
                    }
                    return MockSiteImportReport(
                        source = trimmed,
                        succeeded = false,
                        errorMessage = hint,
                        limitations = listOf(hint),
                    )
                }
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                if (bytes.size > AppTraceConstants.MOCK_STUDIO_MAX_HTML_BYTES) {
                    return MockSiteImportReport(
                        source = trimmed,
                        succeeded = false,
                        errorMessage = "HTML exceeds safe import limit (${AppTraceConstants.MOCK_STUDIO_MAX_HTML_BYTES / 1024} KB).",
                    )
                }
                val html = bytes.toString(Charsets.UTF_8)
                if (html.contains("__NEXT_DATA__") || html.contains("id=\"root\"") || html.contains("id=\"app\"")) {
                    spaHints.add("Detected SPA/SSR root marker — dynamic JS hydration and API routes may need Mock API rules.")
                }
                if (html.contains("serviceWorker", ignoreCase = true)) {
                    spaHints.add("Page references a Service Worker which is not mirrored offline.")
                }

                val entryFile = File(destinationDir, AppTraceConstants.MOCK_STUDIO_DEFAULT_ENTRY_FILE)
                entryFile.writeText(html, Charsets.UTF_8)
                imported.add(AppTraceConstants.MOCK_STUDIO_DEFAULT_ENTRY_FILE)
                totalBytes += bytes.size

                val assetRefs = (cssRegex.findAll(html) + scriptRegex.findAll(html))
                    .map { it.groupValues[1].trim() }
                    .distinct()
                    .take(maxAssets)
                    .toList()

                assetRefs.forEachIndexed { idx, ref ->
                    val resolved = parsed.resolve(ref)
                    if (resolved == null) {
                        missing.add(ref)
                    } else {
                        runCatching {
                            client.newCall(Request.Builder().url(resolved).get().build()).execute().use { assetResp ->
                                if (assetResp.isSuccessful) {
                                    val assetBytes = assetResp.body?.bytes() ?: ByteArray(0)
                                    if (assetBytes.size <= AppTraceConstants.MOCK_STUDIO_MAX_ASSET_BYTES) {
                                        val safeName = resolved.pathSegments.lastOrNull()
                                            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                            ?.takeIf { it.isNotBlank() }
                                            ?: "asset_$idx"
                                        val relative = "assets/${idx}_$safeName"
                                        val outFile = File(destinationDir, relative)
                                        outFile.parentFile?.mkdirs()
                                        outFile.writeBytes(assetBytes)
                                        imported.add(relative)
                                        totalBytes += assetBytes.size
                                    } else {
                                        skipped.add("TOO_LARGE: $ref")
                                    }
                                } else {
                                    missing.add("$ref (HTTP ${assetResp.code})")
                                }
                            }
                        }.onFailure {
                            missing.add(ref)
                        }
                    }
                }
            }

            MockSiteImportReport(
                source = trimmed,
                entryFile = AppTraceConstants.MOCK_STUDIO_DEFAULT_ENTRY_FILE,
                importedFiles = imported,
                skippedFiles = skipped,
                missingReferences = missing,
                spaHints = spaHints,
                limitations = listOf(
                    "Static snapshot only — auth-gated content, CAPTCHAs, CORS, SSR backends, and WebSockets are not cloned.",
                    "Asset filenames are sanitized locally inside assets/ for path safety.",
                ),
                totalBytes = totalBytes,
                succeeded = true,
            )
        }.getOrElse { err ->
            val msg = err.message.orEmpty().lowercase(Locale.US)
            val cleanMsg = when {
                "timeout" in msg -> "Request timed out while importing URL."
                "unable to resolve host" in msg -> "Host could not be resolved (offline or invalid domain)."
                else -> "URL import failed: ${err.message ?: "unknown error"}"
            }
            MockSiteImportReport(
                source = trimmed,
                importedFiles = imported,
                skippedFiles = skipped,
                missingReferences = missing,
                totalBytes = totalBytes,
                succeeded = false,
                errorMessage = cleanMsg,
            )
        }
    }
}
