package com.apptrace.data.bestpractices

import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.RuleSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BestPracticesEngineTest {

    private val analyzer = AppTraceBestPracticesAnalyzer()

    @Test
    fun catalogContainsAllBuiltInRules() {
        val catalog = analyzer.getCatalog()
        assertTrue(catalog.isNotEmpty())
        assertTrue(catalog.any { it.id == "SEC-001" })
        assertTrue(catalog.any { it.id == "KOTLIN-001" })
        assertTrue(catalog.any { it.id == "SOLID-001" })
        assertTrue(catalog.any { it.id == "ARCH-003" })
        assertTrue(catalog.any { it.id == "COMPOSE-002" })
    }

    @Test
    fun profilesContainBuiltInPresets() {
        val profiles = analyzer.getProfiles()
        assertTrue(profiles.size >= 4)
        assertTrue(profiles.any { it.name == "Clean Architecture" })
        assertTrue(profiles.any { it.name == "Android Production" })
    }

    @Test
    fun profileValidationDetectsInvalidRules() {
        val valid = AnalysisProfile("p1", "Test", description = "test", enabledRuleIds = setOf("SEC-001"))
        assertTrue(analyzer.validateProfile(valid))

        val invalid = AnalysisProfile("p2", "Test", description = "test", enabledRuleIds = setOf("INVALID-999"))
        assertFalse(analyzer.validateProfile(invalid))
    }

    @Test
    fun analysisDetectsHardcodedSecretsAndNullSafetyViolations() {
        val sources = mapOf(
            "src/main/kotlin/Secrets.kt" to """
                package com.example
                class Secrets {
                    val apiKey = "secret_key=1234567890abcdef"
                    fun test(str: String?) {
                        val v = str!!
                    }
                }
            """.trimIndent(),
        )

        val profile = AnalysisProfile("p1", "All", description = "test", severityThreshold = RuleSeverity.INFO)
        val result = analyzer.runAnalysis(profile = profile, sourceFiles = sources)

        assertTrue(result.findings.isNotEmpty())
        assertTrue(result.findings.any { it.ruleId == "SEC-001" })
        assertTrue(result.findings.any { it.ruleId == "KOTLIN-001" })
        assertTrue(result.recommendations.isNotEmpty())
        assertEquals("STABLE", result.stabilityReport.stabilityRating)
    }

    @Test
    fun analysisDetectsViewModelContextLeakAndDomainBoundaryViolation() {
        val sources = mapOf(
            "src/main/kotlin/domain/MyUseCase.kt" to """
                package com.example.domain
                import android.view.View
                class MyUseCase
            """.trimIndent(),
            "src/main/kotlin/ui/MainViewModel.kt" to """
                package com.example.ui
                import android.app.Activity
                import androidx.lifecycle.ViewModel
                class MainViewModel(val activity: Activity) : ViewModel()
            """.trimIndent(),
        )

        val profile = AnalysisProfile("p1", "ArchTest", description = "test", severityThreshold = RuleSeverity.INFO)
        val result = analyzer.runAnalysis(profile = profile, sourceFiles = sources)

        assertTrue(result.findings.any { it.ruleId == "ARCH-003" })
        assertTrue(result.findings.any { it.ruleId == "ANDROID-002" })
    }

    @Test
    fun customRulePackImportAndExecutionWorks() {
        val json = """
            {
                "packId": "company-pack",
                "name": "Company Standard",
                "version": "1.0.0",
                "description": "Enforces company logging policy",
                "rules": [
                    {
                        "id": "COMP-001",
                        "name": "No System.out.println",
                        "description": "Use AppTrace or Logcat instead of System.out.println",
                        "category": "KOTLIN_QUALITY",
                        "severity": "HIGH",
                        "patternRegex": "System\\.out\\.println",
                        "explanation": "Raw stdout is unformatted.",
                        "recommendation": "Use Logcat or AppTrace.logEvent."
                    }
                ]
            }
        """.trimIndent()

        val pack = analyzer.importCustomRulePack(json)
        assertEquals("company-pack", pack.packId)
        assertEquals(1, pack.rules.size)

        val sources = mapOf(
            "src/main/kotlin/App.kt" to "fun main() { System.out.println(\"Hello\") }",
        )

        val profile = AnalysisProfile("p1", "CustomTest", description = "test")
        val result = analyzer.runAnalysis(profile = profile, sourceFiles = sources)

        assertTrue(result.findings.any { it.ruleId == "COMP-001" })
    }
}
