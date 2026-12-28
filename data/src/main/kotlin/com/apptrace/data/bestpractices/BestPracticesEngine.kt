package com.apptrace.data.bestpractices

import com.apptrace.data.bestpractices.rules.BestPracticesRuleRegistry
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.BestPracticeFinding
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult
import com.apptrace.domain.bestpractices.CustomRulePack
import com.apptrace.domain.bestpractices.FileRecommendation
import com.apptrace.domain.bestpractices.MaintainabilityAssessmentReport
import com.apptrace.domain.bestpractices.RecommendationAction
import com.apptrace.domain.bestpractices.RuleConfidence
import com.apptrace.domain.bestpractices.RuleSeverity
import com.apptrace.domain.bestpractices.StabilityAssessmentReport
import com.apptrace.domain.bestpractices.VariabilityAssessmentReport

/**
 * Offline Analysis Engine executing rules, evaluating metrics, and generating recommendations.
 */
object BestPracticesEngine {

    fun runAnalysis(
        profile: AnalysisProfile,
        sourceFiles: Map<String, String>,
        customRulePacks: List<CustomRulePack> = emptyList(),
        gitHistory: List<Map<String, String>>? = null,
        onProgress: ((progress: Float, stage: String) -> Unit)? = null,
    ): BestPracticesAnalysisResult {
        val startMs = System.currentTimeMillis()
        onProgress?.invoke(0.1f, "Filtering rules & matching excluded paths...")

        // 1. Path Filtering
        val filteredSources = sourceFiles.filterKeys { path ->
            profile.excludedPaths.none { pattern ->
                val clean = pattern.replace("**", "").replace("*", "")
                path.contains(clean)
            } && (profile.includeTests || (!path.contains("/test/") && !path.contains("Test.kt")))
        }

        val evaluators = BestPracticesRuleRegistry.getEvaluators().filter { evaluator ->
            val def = evaluator.definition
            val isCategoryEnabled = profile.enabledCategoryNames.contains(def.category.name)
            val isExplicitlyEnabled = profile.enabledRuleIds.isEmpty() || profile.enabledRuleIds.contains(def.id)
            val isNotDisabled = !profile.disabledRuleIds.contains(def.id)
            val meetsSeverity = def.severity.level >= profile.severityThreshold.level
            isCategoryEnabled && isExplicitlyEnabled && isNotDisabled && meetsSeverity
        }

        onProgress?.invoke(0.3f, "Executing rule engine across ${filteredSources.size} files...")

        val allFindings = mutableListOf<BestPracticeFinding>()

        // 2. Built-in Rule Analysis
        val totalFiles = filteredSources.size.coerceAtLeast(1)
        var fileIdx = 0
        filteredSources.forEach { (filePath, content) ->
            fileIdx++
            evaluators.forEach { evaluator ->
                val findings = evaluator.evaluate(
                    filePath = filePath,
                    content = content,
                    allSources = filteredSources,
                )
                allFindings.addAll(findings)
            }
            onProgress?.invoke(0.3f + (0.4f * (fileIdx.toFloat() / totalFiles)), "Scanning $filePath")
        }

        // 3. Declarative Custom Rule Packs Analysis
        onProgress?.invoke(0.75f, "Evaluating custom rule packs...")
        customRulePacks.filter { it.enabled }.forEach { pack ->
            pack.rules.forEach { spec ->
                val pattern = runCatching { Regex(spec.patternRegex) }.getOrNull() ?: return@forEach
                filteredSources.forEach { (filePath, content) ->
                    content.lines().forEachIndexed { lineIdx, line ->
                        if (pattern.containsMatchIn(line)) {
                            allFindings.add(
                                BestPracticeFinding(
                                    id = "finding-custom-${spec.id}-$lineIdx",
                                    ruleId = spec.id,
                                    title = spec.name,
                                    severity = parseSeverity(spec.severity),
                                    confidence = RuleConfidence.MEDIUM,
                                    category = parseCategory(spec.category),
                                    explanation = spec.description,
                                    evidence = line.trim(),
                                    filePath = filePath,
                                    startLine = lineIdx + 1,
                                    endLine = lineIdx + 1,
                                    recommendation = FileRecommendation(
                                        action = RecommendationAction.UPDATE,
                                        targetFilePath = filePath,
                                        suggestedClassName = "Custom Refactoring",
                                        detectedProblem = spec.description,
                                        recommendedChange = spec.recommendation,
                                        rationale = "Matched custom rule pack policy ${pack.name}",
                                    ),
                                ),
                            )
                        }
                    }
                }
            }
        }

        onProgress?.invoke(0.85f, "Evaluating Stability, Variability & Maintainability...")

        // 4. Stability Assessment
        val stabilityReport = evaluateStability(filteredSources, allFindings)

        // 5. Variability Assessment
        val variabilityReport = evaluateVariability(filteredSources, gitHistory)

        // 6. Maintainability Assessment
        val maintainabilityReport = evaluateMaintainability(filteredSources, allFindings)

        onProgress?.invoke(1.0f, "Analysis Complete")

        val durationMs = System.currentTimeMillis() - startMs
        val allRecommendations = allFindings.mapNotNull { it.recommendation }

        return BestPracticesAnalysisResult(
            analyzedAtMillis = startMs,
            durationMs = durationMs,
            profileName = profile.name,
            scannedFileCount = filteredSources.size,
            totalFindingsCount = allFindings.size,
            findings = allFindings,
            recommendations = allRecommendations,
            stabilityReport = stabilityReport,
            variabilityReport = variabilityReport,
            maintainabilityReport = maintainabilityReport,
        )
    }

    private fun evaluateStability(sources: Map<String, String>, findings: List<BestPracticeFinding>): StabilityAssessmentReport {
        val mutableExposures = findings.filter { it.ruleId == "KOTLIN-002" }.map { "${it.filePath}:${it.startLine}" }
        val unstableComposables = findings.filter { it.ruleId == "COMPOSE-001" || it.ruleId == "COMPOSE-002" }.map { it.filePath }

        val score = (100 - (findings.size * 5)).coerceIn(10, 100)
        val rating = when {
            score >= 85 -> "STABLE"
            score >= 70 -> "MOSTLY_STABLE"
            score >= 50 -> "POTENTIALLY_UNSTABLE"
            else -> "UNSTABLE"
        }
        val composeRating = if (unstableComposables.isEmpty()) "STABLE" else "POTENTIALLY_UNSTABLE"

        return StabilityAssessmentReport(
            overallStabilityScore = score,
            stabilityRating = rating,
            mutableStateExposures = mutableExposures,
            composeStabilityRating = composeRating,
            unstableComposables = unstableComposables,
            evidence = listOf(
                "Evaluated ${sources.size} source files.",
                "Detected ${mutableExposures.size} mutable state exposures.",
                "Detected ${unstableComposables.size} unstable composables.",
            ),
        )
    }

    private fun evaluateVariability(sources: Map<String, String>, gitHistory: List<Map<String, String>>?): VariabilityAssessmentReport {
        if (gitHistory.isNullOrEmpty()) {
            return VariabilityAssessmentReport(
                variabilityLevel = "UNKNOWN",
                limitations = "No local Git history supplied for commit frequency inspection.",
            )
        }
        val churn = gitHistory.take(10)
        return VariabilityAssessmentReport(
            variabilityLevel = if (gitHistory.size > 20) "HIGH" else "MODERATE",
            highChurnFiles = churn,
            historyObservationWindow = "${gitHistory.size} local commit records",
        )
    }

    private fun evaluateMaintainability(sources: Map<String, String>, findings: List<BestPracticeFinding>): MaintainabilityAssessmentReport {
        val lines = sources.values.sumOf { it.lines().size }
        val godClasses = findings.filter { it.ruleId == "SOLID-001" }.map { it.filePath }
        val score = (100 - (findings.size * 3) - (godClasses.size * 10)).coerceIn(15, 100)

        return MaintainabilityAssessmentReport(
            maintainabilityScore = score,
            complexityScore = (lines / 50).coerceAtLeast(1),
            duplicateCodeRatio = 0.05f,
            technicalDebtHours = (findings.size * 0.5f),
            highComplexitySymbols = godClasses,
            evidence = listOf(
                "Total codebase volume: $lines lines of code across ${sources.size} files.",
                "Oversized files: ${godClasses.size}",
                "Estimated technical debt resolution time: ${(findings.size * 0.5f)} hours.",
            ),
        )
    }

    private fun parseSeverity(sev: String): RuleSeverity = when (sev.uppercase()) {
        "CRITICAL" -> RuleSeverity.CRITICAL
        "HIGH" -> RuleSeverity.HIGH
        "MEDIUM" -> RuleSeverity.MEDIUM
        "LOW" -> RuleSeverity.LOW
        else -> RuleSeverity.INFO
    }

    private fun parseCategory(cat: String): BestPracticeCategory = runCatching {
        BestPracticeCategory.valueOf(cat.uppercase())
    }.getOrDefault(BestPracticeCategory.KOTLIN_QUALITY)
}
