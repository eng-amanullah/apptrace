package com.apptrace.data.bestpractices

import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.CustomRulePack
import com.apptrace.domain.bestpractices.DeclarativeRuleSpec
import com.apptrace.domain.bestpractices.RuleSeverity

/** Storage adapter managing built-in and user custom analysis profiles and rule packs. */
object BestPracticesProfileStore {

    val builtInProfiles: List<AnalysisProfile> = listOf(
        AnalysisProfile(
            id = "clean-arch",
            name = "Clean Architecture",
            description = "Enforces Clean Architecture layers, SOLID principles, and single source of truth.",
            selectedArchitecture = "Clean Architecture",
            enabledCategoryNames = setOf(
                BestPracticeCategory.ARCHITECTURE.name,
                BestPracticeCategory.SOLID_PRINCIPLES.name,
                BestPracticeCategory.KOTLIN_QUALITY.name,
            ),
            strictness = "STRICT",
        ),
        AnalysisProfile(
            id = "android-prod",
            name = "Android Production",
            description = "Production readiness for Android apps: lifecycle, ViewModel context safety, security, error handling.",
            selectedArchitecture = "Android MVVM / MVI",
            enabledCategoryNames = BestPracticeCategory.entries.map { it.name }.toSet(),
            severityThreshold = RuleSeverity.LOW,
            strictness = "STANDARD",
        ),
        AnalysisProfile(
            id = "compose-perf",
            name = "Compose Performance",
            description = "Focuses on Jetpack Compose recomposition, state hoisting, stability, and rendering performance.",
            selectedArchitecture = "Jetpack Compose",
            enabledCategoryNames = setOf(
                BestPracticeCategory.COMPOSE_QUALITY.name,
                BestPracticeCategory.PERFORMANCE_RESOURCES.name,
                BestPracticeCategory.KOTLIN_QUALITY.name,
            ),
            strictness = "STANDARD",
        ),
        AnalysisProfile(
            id = "secure-mobile",
            name = "Secure Mobile App",
            description = "OWASP MASVS security baseline: hardcoded secrets, cleartext network transport, and data leaks.",
            selectedArchitecture = "Secure Mobile",
            enabledCategoryNames = setOf(
                BestPracticeCategory.SECURITY_PRIVACY.name,
                BestPracticeCategory.ERROR_HANDLING.name,
            ),
            severityThreshold = RuleSeverity.MEDIUM,
            strictness = "STRICT",
        ),
    )

    private val userProfiles = mutableListOf<AnalysisProfile>()
    private val customPacks = mutableListOf<CustomRulePack>()

    fun getProfiles(): List<AnalysisProfile> {
        return (builtInProfiles + userProfiles).distinctBy { it.id }
    }

    fun saveProfile(profile: AnalysisProfile) {
        synchronized(userProfiles) {
            userProfiles.removeAll { it.id == profile.id }
            userProfiles.add(profile.copy(isCustom = true))
        }
    }

    fun deleteProfile(profileId: String) {
        synchronized(userProfiles) {
            userProfiles.removeAll { it.id == profileId }
        }
    }

    fun getCustomRulePacks(): List<CustomRulePack> {
        return synchronized(customPacks) { customPacks.toList() }
    }

    fun toggleCustomRulePack(packId: String, enabled: Boolean) {
        synchronized(customPacks) {
            val idx = customPacks.indexOfFirst { it.packId == packId }
            if (idx >= 0) {
                val existing = customPacks[idx]
                customPacks[idx] = existing.copy(enabled = enabled)
            }
        }
    }

    fun removeCustomRulePack(packId: String) {
        synchronized(customPacks) {
            customPacks.removeAll { it.packId == packId }
        }
    }

    fun importCustomRulePack(content: String): CustomRulePack {
        require(content.isNotBlank()) { "Rule pack content cannot be empty" }
        val packId = extractJsonValue(content, "packId") ?: "custom-pack-${System.currentTimeMillis()}"
        val name = extractJsonValue(content, "name") ?: "Custom Rule Pack"
        val version = extractJsonValue(content, "version") ?: "1.0.0"
        val author = extractJsonValue(content, "author") ?: "Developer"
        val description = extractJsonValue(content, "description") ?: "Declarative Custom Rules"

        val ruleBlocks = content.split('{').drop(2)
        val ruleSpecs = mutableListOf<DeclarativeRuleSpec>()

        ruleBlocks.forEach { block ->
            val ruleId = extractJsonValue(block, "id") ?: return@forEach
            val ruleName = extractJsonValue(block, "name") ?: ruleId
            val ruleDesc = extractJsonValue(block, "description") ?: ""
            val patternRegex = extractJsonValue(block, "patternRegex") ?: return@forEach
            val category = extractJsonValue(block, "category") ?: "KOTLIN_QUALITY"
            val severity = extractJsonValue(block, "severity") ?: "MEDIUM"
            val explanation = extractJsonValue(block, "explanation") ?: "Custom rule match"
            val recommendation = extractJsonValue(block, "recommendation") ?: "Refactor matching code"

            ruleSpecs.add(
                DeclarativeRuleSpec(
                    id = ruleId,
                    name = ruleName,
                    description = ruleDesc,
                    category = category,
                    severity = severity,
                    patternRegex = patternRegex,
                    explanation = explanation,
                    recommendation = recommendation,
                ),
            )
        }

        val pack = CustomRulePack(
            packId = packId,
            name = name,
            version = version,
            author = author,
            description = description,
            enabled = true,
            rules = ruleSpecs,
        )

        synchronized(customPacks) {
            customPacks.removeAll { it.packId == packId }
            customPacks.add(pack)
        }
        return pack
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val regex = Regex(""""$key"\s*:\s*"([^"]+)"""")
        val match = regex.find(json)?.groupValues?.getOrNull(1) ?: return null
        return match.replace("\\\\", "\\")
    }
}
