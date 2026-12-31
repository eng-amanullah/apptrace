package com.apptrace.core.format

private val BASE64_WHITESPACE_REGEX = Regex(pattern = "\\s+")
private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

private val BASE64_DECODE_TABLE: IntArray = IntArray(size = 128) { -1 }.apply {
    BASE64_ALPHABET.forEachIndexed { index, ch ->
        this[ch.code] = index
    }
}

/**
 * Pure-Kotlin RFC 4648 Base64 decoder (also supports optional `data:<mime>;base64,` URI prefixes).
 * Avoids `java.util.Base64` (API 26+), `android.util.Base64` (unavailable in JVM tests), and
 * Kotlin stdlib experimental APIs so it works identically on Android API 24+ and all Kotlin runtimes.
 */
object Base64PayloadCodec {

    /** Decodes [raw] Base64 text into raw bytes, or returns `null` if the input is malformed. */
    fun decodeOrNull(raw: String): ByteArray? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ByteArray(size = 0)
        val payload = if (trimmed.startsWith(prefix = "data:", ignoreCase = true)) {
            val commaIdx = trimmed.indexOf(char = ',')
            if (commaIdx >= 0) trimmed.substring(startIndex = commaIdx + 1) else trimmed
        } else {
            trimmed
        }
        val compact = BASE64_WHITESPACE_REGEX.replace(input = payload, replacement = "")
        if (compact.isEmpty()) return ByteArray(size = 0)
        if (compact.length % 4 != 0) return null

        val padding = when {
            compact.endsWith(suffix = "==") -> 2
            compact.endsWith(suffix = "=") -> 1
            else -> 0
        }
        val out = ByteArray(size = (compact.length / 4) * 3 - padding)
        var outIndex = 0
        var i = 0
        while (i < compact.length) {
            val c0 = decodeChar(ch = compact[i]) ?: return null
            val c1 = decodeChar(ch = compact[i + 1]) ?: return null
            val ch2 = compact[i + 2]
            val ch3 = compact[i + 3]
            val isLastBlock = i + 4 == compact.length
            val c2 = if (ch2 == '=') {
                if (!isLastBlock || ch3 != '=') return null
                -1
            } else {
                decodeChar(ch = ch2) ?: return null
            }
            val c3 = if (ch3 == '=') {
                if (!isLastBlock) return null
                -1
            } else {
                decodeChar(ch = ch3) ?: return null
            }

            val triplet = (c0 shl 18) or (c1 shl 12) or
                ((if (c2 >= 0) c2 else 0) shl 6) or
                (if (c3 >= 0) c3 else 0)

            out[outIndex++] = ((triplet shr 16) and 0xFF).toByte()
            if (c2 >= 0) out[outIndex++] = ((triplet shr 8) and 0xFF).toByte()
            if (c3 >= 0) out[outIndex++] = (triplet and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun decodeChar(ch: Char): Int? {
        val code = ch.code
        if (code >= BASE64_DECODE_TABLE.size) return null
        return BASE64_DECODE_TABLE[code].takeIf { it >= 0 }
    }
}
