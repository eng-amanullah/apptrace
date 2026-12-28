package com.apptrace.domain.bestpractices

/**
 * Public SDK Analyzer Facade.
 * Consumed by the Host App and CLI tools to execute best-practice analysis.
 * Contains zero UI, Compose, or Fragment dependencies.
 */
interface BestPracticesAnalyzer {

    /** Returns the catalog of all known best-practice rule definitions. */
    fun getCatalog(): List<RuleDefinition>

    /** Returns all available analysis profiles (built-in and custom). */
    fun getProfiles(): List<AnalysisProfile>

    /** Validates an analysis profile for duplicate IDs or invalid rules. */
    fun validateProfile(profile: AnalysisProfile): Boolean

    /** Saves a new or modified user profile. */
    fun saveProfile(profile: AnalysisProfile)

    /** Deletes a custom profile. */
    fun deleteProfile(profileId: String)

    /** Imports and validates a custom declarative rule pack (JSON/YAML). */
    fun importCustomRulePack(jsonOrYamlContent: String): CustomRulePack

    /** Returns all imported custom rule packs. */
    fun getCustomRulePacks(): List<CustomRulePack>

    /** Toggles activation of a custom rule pack. */
    fun toggleCustomRulePack(packId: String, enabled: Boolean)

    /** Deletes an imported custom rule pack. */
    fun removeCustomRulePack(packId: String)

    /**
     * Executes offline best-practices analysis against [sourceFiles].
     *
     * @param profile The analysis profile specifying enabled rules and thresholds.
     * @param sourceFiles Map of relative/absolute file path to source text.
     * @param gitHistory Optional commit log history for variability assessment.
     * @param onProgress Callback invoked during analysis stages (0.0 to 1.0).
     */
    fun runAnalysis(
        profile: AnalysisProfile,
        sourceFiles: Map<String, String>,
        gitHistory: List<Map<String, String>>? = null,
        onProgress: ((progress: Float, stage: String) -> Unit)? = null,
    ): BestPracticesAnalysisResult
}
