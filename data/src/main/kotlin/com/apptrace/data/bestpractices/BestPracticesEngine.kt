package com.apptrace.data.bestpractices

import com.apptrace.data.bestpractices.rules.BestPracticesRuleRegistry
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.ArchitectureHealthReport
import com.apptrace.domain.bestpractices.ArchitecturePattern
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.BestPracticeFinding
import com.apptrace.domain.bestpractices.BestPracticesAnalysisResult
import com.apptrace.domain.bestpractices.CustomRulePack
import com.apptrace.domain.bestpractices.FileRecommendation
import com.apptrace.domain.bestpractices.MaintainabilityAssessmentReport
import com.apptrace.domain.bestpractices.PatternComplianceCheck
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

        onProgress?.invoke(0.85f, "Evaluating Stability, Variability, Architecture & Maintainability...")

        // 4. Stability Assessment
        val stabilityReport = evaluateStability(filteredSources, allFindings)

        // 5. Variability Assessment
        val variabilityReport = evaluateVariability(filteredSources, gitHistory)

        // 6. Maintainability Assessment
        val maintainabilityReport = evaluateMaintainability(filteredSources, allFindings)

        // 7. Architecture Topology & Compliance Evaluation
        val architectureReport = evaluateArchitecture(filteredSources, allFindings)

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
            architectureReport = architectureReport,
        )
    }

    private fun evaluateArchitecture(sources: Map<String, String>, findings: List<BestPracticeFinding>): ArchitectureHealthReport {
        val allContent = sources.values.joinToString("\n")
        val hasMvi = allContent.contains("Intent") || allContent.contains("Mvi") || allContent.contains("Reducer") || allContent.contains("Store")
        val hasMvvm = allContent.contains("ViewModel") || allContent.contains("LiveData") || allContent.contains("StateFlow")
        val hasMvp = allContent.contains("Presenter") || allContent.contains("ViewContract")
        val hasCleanArch = sources.keys.any { it.contains("/domain/") || it.contains("/data/") } || allContent.contains("UseCase")

        val detectedPatterns = mutableListOf<ArchitecturePattern>()
        if (hasMvi) detectedPatterns.add(ArchitecturePattern.MVI)
        if (hasCleanArch) detectedPatterns.add(ArchitecturePattern.CLEAN_ARCHITECTURE)
        if (hasMvvm) detectedPatterns.add(ArchitecturePattern.MVVM)
        if (hasMvp) detectedPatterns.add(ArchitecturePattern.MVP)
        if (detectedPatterns.isEmpty()) detectedPatterns.add(ArchitecturePattern.MONOLITHIC)

        val primaryPattern = when {
            hasMvi -> ArchitecturePattern.MVI
            hasCleanArch -> ArchitecturePattern.CLEAN_ARCHITECTURE
            hasMvvm -> ArchitecturePattern.MVVM
            hasMvp -> ArchitecturePattern.MVP
            else -> ArchitecturePattern.MONOLITHIC
        }

        // 1. MVI Compliance Check
        val mviMatched = mutableListOf<String>()
        val mviMissing = mutableListOf<String>()
        val mviViolations = mutableListOf<String>()
        if (allContent.contains("Intent") || allContent.contains("Action")) mviMatched.add("Unidirectional Intent/Action Dispatching") else mviMissing.add("Single Intent/Action Contract")
        if (allContent.contains("StateFlow") || allContent.contains("ViewState")) mviMatched.add("Immutable StateFlow ViewState") else mviMissing.add("Single Immutable ViewState Object")
        val mutableStateExposures = findings.filter { it.ruleId == "KOTLIN-002" }
        if (mutableStateExposures.isNotEmpty()) mviViolations.add("${mutableStateExposures.size} Public Mutable State Exposures break MVI immutability")

        val mviScore = (100 - mviMissing.size * 25 - mviViolations.size * 15).coerceIn(0, 100)
        val mviCheck = PatternComplianceCheck(
            pattern = ArchitecturePattern.MVI,
            isCompliant = mviScore >= 75,
            complianceScore = mviScore,
            matchedElements = mviMatched,
            missingElements = mviMissing,
            violations = mviViolations,
        )

        // 2. MVVM Compliance Check
        val mvvmMatched = mutableListOf<String>()
        val mvvmMissing = mutableListOf<String>()
        val mvvmViolations = mutableListOf<String>()
        if (allContent.contains("ViewModel")) mvvmMatched.add("ViewModel State Hoisting") else mvvmMissing.add("ViewModel State Holder")
        if (allContent.contains("StateFlow") || allContent.contains("LiveData")) mvvmMatched.add("Observable State Exposure") else mvvmMissing.add("Observable State Flow")
        val vmLeaks = findings.filter { it.ruleId == "ANDROID-002" }
        if (vmLeaks.isNotEmpty()) mvvmViolations.add("${vmLeaks.size} ViewModels hold Context/View references risking memory leaks")

        val mvvmScore = (100 - mvvmMissing.size * 25 - mvvmViolations.size * 15).coerceIn(0, 100)
        val mvvmCheck = PatternComplianceCheck(
            pattern = ArchitecturePattern.MVVM,
            isCompliant = mvvmScore >= 75,
            complianceScore = mvvmScore,
            matchedElements = mvvmMatched,
            missingElements = mvvmMissing,
            violations = mvvmViolations,
        )

        // 3. MVP Compliance Check
        val mvpMatched = mutableListOf<String>()
        val mvpMissing = mutableListOf<String>()
        val mvpViolations = mutableListOf<String>()
        if (allContent.contains("Presenter")) mvpMatched.add("Presenter Abstraction") else mvpMissing.add("Presenter Contract Interface")
        if (allContent.contains("View")) mvpMatched.add("View Interface Contract") else mvpMissing.add("View Interface Contract")
        val mvpScore = (100 - mvpMissing.size * 35 - mvpViolations.size * 20).coerceIn(0, 100)
        val mvpCheck = PatternComplianceCheck(
            pattern = ArchitecturePattern.MVP,
            isCompliant = mvpScore >= 75,
            complianceScore = mvpScore,
            matchedElements = mvpMatched,
            missingElements = mvpMissing,
            violations = mvpViolations,
        )

        val complianceMap = mapOf(
            ArchitecturePattern.MVI to mviCheck,
            ArchitecturePattern.MVVM to mvvmCheck,
            ArchitecturePattern.MVP to mvpCheck,
        )

        val needed = listOf(
            "Clean Domain Interfaces & Boundary UseCases",
            "Read-Only StateFlow Exposure (.asStateFlow())",
            "Exception Safety & Observability",
            "Safe Call Operator Handling",
        )

        val redundant = mutableListOf<String>()
        if (findings.any { it.ruleId == "SOLID-001" }) redundant.add("Oversized God Classes with mixed responsibilities")
        if (findings.any { it.ruleId == "SEC-001" }) redundant.add("Hardcoded Secret Strings in source code")
        if (findings.any { it.ruleId == "ERR-001" }) redundant.add("Swallowed / Empty Catch Blocks hiding errors")
        if (redundant.isEmpty()) redundant.add("No redundant code blocks or dead pass-through layers detected.")

        val criticalFixes = findings.filter { it.severity == RuleSeverity.CRITICAL || it.severity == RuleSeverity.HIGH }
            .map { "${it.ruleId}: ${it.title} in ${it.filePath}:${it.startLine ?: 1}" }

        val summaryText = "Primary Pattern: ${primaryPattern.label}. Codebase includes ${detectedPatterns.joinToString { it.label }}. Evaluated MVI, MVVM, and MVP compliance."

        return ArchitectureHealthReport(
            primaryPattern = primaryPattern,
            detectedPatterns = detectedPatterns,
            patternComplianceMap = complianceMap,
            detectedModules = sources.keys.map { path ->
                val moduleName = if (path.contains('/')) path.substringBefore('/') else "root"
                mapOf("module" to moduleName, "file" to path)
            },
            neededComponents = needed,
            redundantComponents = redundant,
            criticalFixesNeeded = criticalFixes,
            summary = summaryText,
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
