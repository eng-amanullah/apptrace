package com.apptrace.core.network

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.format.Base64PayloadCodec
import com.apptrace.domain.model.MultipartPartMetadata
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.Buffer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream

private const val MAX_INLINE_TEXT_PART_BYTES = 1024L
private const val GRPC_HEADER_BYTES = 5
private const val MAX_HEX_PREVIEW_BYTES = 32
private val DISPOSITION_NAME_REGEX = Regex(pattern = """\bname\s*=\s*"([^"]*)"""", option = RegexOption.IGNORE_CASE)
private val DISPOSITION_FILENAME_REGEX = Regex(pattern = """\bfilename\s*=\s*"([^"]*)"""", option = RegexOption.IGNORE_CASE)

/**
 * Extracts structured metadata for every part of a [MultipartBody] without reading binary payloads.
 * Returns an empty list when [body] is not an OkHttp [MultipartBody].
 */
internal fun extractMultipartParts(body: RequestBody?): List<MultipartPartMetadata> {
    if (body !is MultipartBody) return emptyList()
    return body.parts.map { part ->
        val disposition = part.headers?.get("Content-Disposition").orEmpty()
        val fieldName = DISPOSITION_NAME_REGEX.find(input = disposition)?.groupValues?.getOrNull(index = 1)
        val filename = DISPOSITION_FILENAME_REGEX.find(input = disposition)?.groupValues?.getOrNull(index = 1)
        val contentType = part.body.contentType()?.toString()
        val sizeBytes = runCatching { part.body.contentLength() }.getOrDefault(defaultValue = -1L)
            .coerceAtLeast(minimumValue = 0L)
        MultipartPartMetadata(
            fieldName = fieldName,
            filename = filename,
            contentType = contentType,
            sizeBytes = sizeBytes,
        )
    }
}

/**
 * Formats an OkHttp [MultipartBody] into a concise, readable summary without dumping raw binary
 * image or file bytes into logs. Small text form fields are safely inlined and sanitized.
 */
internal fun formatMultipartBodySummary(
    body: MultipartBody,
    parts: List<MultipartPartMetadata>,
    config: AppTraceConfig,
): String = buildString {
    val mime = body.contentType().let { "${it.type}/${it.subtype}" }
    val partWord = if (body.size == 1) "part" else "parts"
    appendLine(value = "[$mime · ${body.size} $partWord · boundary=${body.boundary}]")
    body.parts.forEachIndexed { index, part ->
        val meta = parts.getOrNull(index = index) ?: MultipartPartMetadata()
        val nameLabel = meta.fieldName?.takeIf { it.isNotBlank() } ?: "part_$index"
        val partMediaType = part.body.contentType()
        val mimeLabel = partMediaType?.let { "${it.type}/${it.subtype}" }
        val sizeLabel = AppTraceFormat.bytes(size = meta.sizeBytes)
        val isFile = !meta.filename.isNullOrBlank() || isBinaryMediaType(mediaType = partMediaType)
        if (isFile) {
            val details = buildList {
                meta.filename?.takeIf { it.isNotBlank() }?.let { add("file: $it") }
                mimeLabel?.let { add(it) }
                if (meta.sizeBytes > 0L) add(sizeLabel)
            }.joinToString(separator = " · ")
            append("• $nameLabel")
            if (details.isNotEmpty()) append(" ($details)")
        } else {
            val details = buildList {
                mimeLabel?.let { add(it) }
                if (meta.sizeBytes > 0L) add(sizeLabel)
            }.joinToString(separator = " · ")
            append("• $nameLabel")
            if (details.isNotEmpty()) append(" ($details)")
            readSmallTextPart(body = part.body, config = config)?.let { textValue ->
                append(" = \"$textValue\"")
            }
        }
        if (index < body.parts.lastIndex) appendLine()
    }
}

/** Formats a placeholder summary for binary request or response bodies. */
internal fun formatBinaryBodySummary(
    contentType: MediaType?,
    sizeBytes: Long,
    label: String,
): String {
    val mimeLabel = contentType?.let { "${it.type}/${it.subtype}" } ?: "application/octet-stream"
    return "[$label · $mimeLabel · ${AppTraceFormat.bytes(size = sizeBytes)}]"
}

/** Returns `true` when [mediaType] represents a gRPC payload (`application/grpc*`). */
internal fun isGrpcMediaType(mediaType: MediaType?): Boolean {
    if (mediaType == null) return false
    return mediaType.type.equals(other = "application", ignoreCase = true) &&
        mediaType.subtype.lowercase(locale = Locale.US).startsWith(prefix = "grpc")
}

/**
 * Formats a gRPC length-prefixed binary frame into a readable diagnostic summary
 * including compression flag, declared frame length, gRPC status, and safe hex preview.
 */
internal fun formatGrpcBodySummary(
    bytes: ByteArray,
    contentType: MediaType?,
    grpcStatus: String? = null,
    grpcMessage: String? = null,
    label: String = "gRPC",
): String = buildString {
    val mimeLabel = contentType?.let { "${it.type}/${it.subtype}" } ?: "application/grpc"
    if (bytes.size >= GRPC_HEADER_BYTES) {
        val compressed = bytes[0].toInt() and 0xFF
        val frameLength = ((bytes[1].toInt() and 0xFF) shl 24) or
            ((bytes[2].toInt() and 0xFF) shl 16) or
            ((bytes[3].toInt() and 0xFF) shl 8) or
            (bytes[4].toInt() and 0xFF)
        val details = buildList {
            add(mimeLabel)
            add("compressed=${compressed != 0}")
            add("frame=$frameLength B")
            grpcStatus?.takeIf { it.isNotBlank() }?.let { add("grpc-status=$it") }
            grpcMessage?.takeIf { it.isNotBlank() }?.let { add("grpc-message=$it") }
        }.joinToString(separator = " · ")
        append("[$label · $details]")
        if (bytes.size > GRPC_HEADER_BYTES) {
            val payloadBytes = bytes.copyOfRange(
                fromIndex = GRPC_HEADER_BYTES,
                toIndex = minOf(bytes.size, GRPC_HEADER_BYTES + MAX_HEX_PREVIEW_BYTES),
            )
            append("\nhex: ")
            append(payloadBytes.toHexPreview())
            if (bytes.size - GRPC_HEADER_BYTES > MAX_HEX_PREVIEW_BYTES) append(" …")
            val printable = payloadBytes.toPrintableAsciiPreview()
            if (printable.isNotBlank()) {
                append("\nascii: ")
                append(printable)
            }
        }
    } else {
        val details = buildList {
            add(mimeLabel)
            add(AppTraceFormat.bytes(size = bytes.size.toLong()))
            grpcStatus?.takeIf { it.isNotBlank() }?.let { add("grpc-status=$it") }
            grpcMessage?.takeIf { it.isNotBlank() }?.let { add("grpc-message=$it") }
        }.joinToString(separator = " · ")
        append("[$label · $details]")
    }
}

/** Returns `true` for media types whose raw bytes should not be decoded as UTF-8 text. */
internal fun isBinaryMediaType(mediaType: MediaType?): Boolean {
    if (mediaType == null) return false
    val type = mediaType.type.lowercase(locale = Locale.US)
    if (type == "image" || type == "video" || type == "audio" || type == "font" || type == "multipart") {
        return true
    }
    val subtype = mediaType.subtype.lowercase(locale = Locale.US)
    return subtype == "octet-stream" ||
        subtype == "pdf" ||
        subtype == "zip" ||
        subtype == "gzip" ||
        subtype == "protobuf" ||
        subtype == "x-protobuf" ||
        subtype == "msgpack" ||
        subtype == "cbor" ||
        subtype.startsWith(prefix = "grpc") ||
        subtype.endsWith(suffix = "+protobuf")
}

/**
 * Decodes `gzip` or `deflate` encoded payload bytes into bounded UTF-8 text.
 * Returns `null` if [contentEncoding] is unsupported or decompression fails.
 */
internal fun tryDecompressEncodedBytes(
    bytes: ByteArray,
    contentEncoding: String?,
    maxBytes: Long,
): String? {
    val encoding = contentEncoding?.trim()?.lowercase(locale = Locale.US) ?: return null
    if (bytes.isEmpty()) return ""
    return runCatching {
        val inputStream = when (encoding) {
            "gzip", "x-gzip" -> GZIPInputStream(ByteArrayInputStream(bytes))
            "deflate" -> InflaterInputStream(ByteArrayInputStream(bytes))
            else -> return null
        }
        val limit = maxBytes.coerceIn(minimumValue = 1024L, maximumValue = 2L * 1024L * 1024L).toInt()
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(size = 4096)
        var truncated = false
        inputStream.use { stream ->
            while (output.size() < limit) {
                val read = stream.read(buffer, 0, minOf(buffer.size, limit - output.size()))
                if (read <= 0) break
                output.write(buffer, 0, read)
            }
            if (stream.read() != -1) truncated = true
        }
        val decoded = output.toString(StandardCharsets.UTF_8.name())
        if (truncated) "$decoded\n… [truncated decompressed $encoding body]" else decoded
    }.getOrNull()
}

/**
 * Decodes a Base64 string (optionally prefixed with a `data:<mime>;base64,` URI header) into bytes.
 * Returns `null` when the payload is not valid Base64.
 */
internal fun decodeBase64Payload(raw: String): ByteArray? =
    Base64PayloadCodec.decodeOrNull(raw = raw)

private fun ByteArray.toHexPreview(): String =
    joinToString(separator = " ") { b ->
        String.format(Locale.US, "%02X", b.toInt() and 0xFF)
    }

private fun ByteArray.toPrintableAsciiPreview(): String =
    buildString(capacity = size) {
        for (b in this@toPrintableAsciiPreview) {
            val code = b.toInt() and 0xFF
            append(if (code in 32..126) code.toChar() else '.')
        }
    }

private fun readSmallTextPart(body: RequestBody, config: AppTraceConfig): String? {
    if (body.isOneShot() || body.isDuplex()) return null
    val declaredLength = runCatching { body.contentLength() }.getOrDefault(defaultValue = -1L)
    if (declaredLength > MAX_INLINE_TEXT_PART_BYTES) {
        return "[text part · ${AppTraceFormat.bytes(size = declaredLength)}]"
    }
    return runCatching {
        val buffer = Buffer()
        body.writeTo(sink = buffer)
        if (buffer.size > MAX_INLINE_TEXT_PART_BYTES) {
            "[text part · ${AppTraceFormat.bytes(size = buffer.size)}]"
        } else {
            val charset = body.contentType()?.charset(defaultValue = StandardCharsets.UTF_8)
                ?: StandardCharsets.UTF_8
            config.sanitizeBody(body = buffer.readString(charset = charset))
        }
    }.getOrNull()
}
