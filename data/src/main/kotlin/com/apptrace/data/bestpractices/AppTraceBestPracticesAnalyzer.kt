package com.apptrace.data.bestpractices

import com.apptrace.data.bestpractices.rules.BestPracticesRuleRegistry
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult
import com.apptrace.domain.bestpractices.BestPracticesAnalyzer
import com.apptrace.domain.bestpractices.CustomRulePack
import com.apptrace.domain.bestpractices.RuleDefinition

/**
 * Concrete implementation of [BestPracticesAnalyzer] domain interface.
 * Decoupled from Host App UI, Compose screens, or Fragment views.
 */
class AppTraceBestPracticesAnalyzer : BestPracticesAnalyzer {

    override fun getCatalog(): List<RuleDefinition> = BestPracticesRuleRegistry.getCatalog()

    override fun getProfiles(): List<AnalysisProfile> = BestPracticesProfileStore.getProfiles()

    override fun validateProfile(profile: AnalysisProfile): Boolean {
        if (profile.id.isBlank() || profile.name.isBlank()) return false
        val catalogIds = getCatalog().map { it.id }.toSet()
        val invalidRuleIds = profile.enabledRuleIds.filter { it !in catalogIds }
        return invalidRuleIds.isEmpty()
    }

    override fun saveProfile(profile: AnalysisProfile) {
        BestPracticesProfileStore.saveProfile(profile)
    }

    override fun deleteProfile(profileId: String) {
        BestPracticesProfileStore.deleteProfile(profileId)
    }

    override fun importCustomRulePack(jsonOrYamlContent: String): CustomRulePack {
        return BestPracticesProfileStore.importCustomRulePack(jsonOrYamlContent)
    }

    override fun getCustomRulePacks(): List<CustomRulePack> {
        return BestPracticesProfileStore.getCustomRulePacks()
    }

    override fun toggleCustomRulePack(packId: String, enabled: Boolean) {
        BestPracticesProfileStore.toggleCustomRulePack(packId, enabled)
    }

    override fun removeCustomRulePack(packId: String) {
        BestPracticesProfileStore.removeCustomRulePack(packId)
    }

    override fun runAnalysis(
        profile: AnalysisProfile,
        sourceFiles: Map<String, String>,
        gitHistory: List<Map<String, String>>?,
        onProgress: ((progress: Float, stage: String) -> Unit)?,
    ): BestPracticesAnalysisResult {
        val customPacks = getCustomRulePacks()
        return BestPracticesEngine.runAnalysis(
            profile = profile,
            sourceFiles = sourceFiles,
            customRulePacks = customPacks,
            gitHistory = gitHistory,
            onProgress = onProgress,
        )
    }
}
