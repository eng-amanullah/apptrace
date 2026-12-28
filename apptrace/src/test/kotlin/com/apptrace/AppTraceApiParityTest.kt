package com.apptrace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppTraceApiParityTest {
    @Test
    fun debugAndNoOpExposeSamePublicFunctionsAndProperties() {
        val debugFile = findSourceFile(
            relativePath = "apptrace/src/main/kotlin/com/apptrace/AppTrace.kt",
        )
        val noOpFile = findSourceFile(
            relativePath = "apptrace-no-op/src/main/kotlin/com/apptrace/AppTrace.kt",
        )
        assertTrue("Debug AppTrace.kt not found", debugFile != null)
        assertTrue("No-op AppTrace.kt not found", noOpFile != null)

        val debugSignatures = extractPublicSignatures(file = debugFile!!)
        val noOpSignatures = extractPublicSignatures(file = noOpFile!!)
        assertEquals(
            "Public API signature mismatch between :apptrace and :apptrace-no-op",
            debugSignatures,
            noOpSignatures,
        )
    }

    private fun extractPublicSignatures(file: File): Set<String> {
        val lines = file.readLines()
        val signatures = mutableSetOf<String>()
        var insideObjectAppTrace = false

        for (line in lines) {
            if (line.trim().startsWith("object AppTrace")) {
                insideObjectAppTrace = true
                continue
            }
            if (!insideObjectAppTrace) continue

            // Only inspect direct members of `object AppTrace` (indented by 4 spaces)
            if (line.startsWith("    ") && !line.startsWith("        ")) {
                val trimmed = line.trim()
                if (trimmed.startsWith("private ") || trimmed.startsWith("internal ") || trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                    continue
                }
                if (trimmed.startsWith("@")) {
                    // Compose annotation or similar on top-level member
                    continue
                }
                if (trimmed.startsWith("fun ")) {
                    val funName = trimmed.substringAfter("fun ").substringBefore("(").trim()
                    if (funName.isNotEmpty()) {
                        signatures.add("fun $funName")
                    }
                } else if (trimmed.startsWith("val ") || trimmed.startsWith("var ")) {
                    val propName = trimmed.substringAfter("v").substringAfter(" ").substringBefore(":").substringBefore("=").trim()
                    if (propName.isNotEmpty()) {
                        signatures.add("prop $propName")
                    }
                }
            }
        }
        return signatures
    }

    private fun findSourceFile(relativePath: String): File? {
        var current: File? = File(System.getProperty("user.dir"))
        repeat(8) {
            val curr = current ?: return null
            val candidate = File(curr, relativePath)
            if (candidate.exists()) return candidate
            current = curr.parentFile
        }
        return null
    }
}
