package com.apptrace.feature.mockstudio.engine

import android.net.Uri
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.mockstudio.model.MockSiteProject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.util.Locale

/**
 * Serves isolated mock website directories over a virtual HTTPS origin
 * (`https://appassets.androidplatform.net/mock-site/<projectId>/`) via [WebViewAssetLoader],
 * avoiding unsafe `file://` URL access defaults.
 */
object MockSiteLocalRuntime {

    fun virtualStartUrl(project: MockSiteProject): String {
        val entry = project.entryFile.trimStart('/')
        return "https://${AppTraceConstants.MOCK_STUDIO_VIRTUAL_HOST}${AppTraceConstants.MOCK_STUDIO_VIRTUAL_PATH_PREFIX}${project.id}/$entry"
    }

    fun createAssetLoader(
        project: MockSiteProject,
        projectDir: File,
    ): WebViewAssetLoader {
        val prefix = "${AppTraceConstants.MOCK_STUDIO_VIRTUAL_PATH_PREFIX}${project.id}/"
        val canonicalRoot = projectDir.canonicalFile
        val canonicalPrefix = canonicalRoot.path + File.separator

        val handler = WebViewAssetLoader.PathHandler { relativePath ->
            val sanitized = relativePath.trimStart('/')
            val candidate = File(canonicalRoot, sanitized).canonicalFile
            val target = when {
                candidate.path.startsWith(canonicalPrefix) && candidate.isFile -> candidate
                project.spaFallbackEnabled && !sanitized.contains('.') -> {
                    File(canonicalRoot, project.entryFile).canonicalFile
                }
                else -> null
            } ?: return@PathHandler null

            if (!target.path.startsWith(canonicalPrefix) || !target.exists()) return@PathHandler null
            val mime = guessMimeType(target.name)
            runCatching {
                WebResourceResponse(mime, "UTF-8", FileInputStream(target))
            }.getOrNull()
        }

        return WebViewAssetLoader.Builder()
            .setDomain(AppTraceConstants.MOCK_STUDIO_VIRTUAL_HOST)
            .addPathHandler(prefix, handler)
            .build()
    }

    fun offlineBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "application/json",
        "UTF-8",
        503,
        "Blocked Offline",
        mapOf("X-AppTrace-Mock-Studio" to "BLOCKED_EXTERNAL"),
        ByteArrayInputStream("""{"error":"External network blocked by Mock Website Studio"}""".toByteArray(Charsets.UTF_8)),
    )

    fun isExternalRequest(uri: Uri?): Boolean {
        val host = uri?.host ?: return false
        return !host.equals(AppTraceConstants.MOCK_STUDIO_VIRTUAL_HOST, ignoreCase = true)
    }

    fun guessMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js", "mjs" -> "application/javascript"
        "json", "map" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "ico" -> "image/x-icon"
        "woff" -> "font/woff"
        "woff2" -> "font/woff2"
        "ttf" -> "font/ttf"
        "xml" -> "application/xml"
        else -> "text/plain"
    }
}
