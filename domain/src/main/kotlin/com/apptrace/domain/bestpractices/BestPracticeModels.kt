package com.apptrace.domain.bestpractices

/**
 * Hierarchical domain categories for best-practice rules.
 */
enum class BestPracticeCategory(val label: String, val description: String) {
    ARCHITECTURE("Architecture & Design", "Clean Architecture, Layered/MVI patterns, module boundaries, DIP, SoC."),
    SOLID_PRINCIPLES("SOLID Principles", "SRP, OCP, LSP, ISP, DIP, DRY, KISS, YAGNI, Composition over Inheritance."),
    KOTLIN_QUALITY("Kotlin Code Quality", "Null safety, Sealed/Data classes, extension functions, immutability, Coroutines/Flow."),
    ANDROID_BEST_PRACTICES("Android & Components", "Activity/Fragment lifecycle, ViewModel, WorkManager, Room/DataStore, permissions."),
    COMPOSE_QUALITY("Jetpack Compose", "Composable responsibilities, state hoisting, stability, recomposition optimization."),
    SECURITY_PRIVACY("Security & Privacy", "OWASP MASVS, secure storage, TLS, hardcoded secrets, data minimization."),
    PERFORMANCE_RESOURCES("Performance & Memory", "CPU/Memory efficiency, GC risks, main thread blocking, rendering performance."),
    TESTABILITY("Testing & Testability", "Unit/UI testing, test isolation, test doubles, deterministic assertions."),
    CONCURRENCY("Concurrency & Async", "Thread safety, structured concurrency, coroutine cancellation, Flow backpressure."),
    ERROR_HANDLING("Error Handling", "Null safety, input validation, swallowed exceptions, retry policies, cleanup."),
    MAINTAINABILITY_STABILITY("Stability & Maintainability", "Dependency stability, state ownership, local Git churn, coupling & cohesion."),
}

/** Supported architecture patterns. */
enum class ArchitecturePattern(val label: String, val description: String) {
    MVI("Model-View-Intent (MVI)", "Unidirectional data flow with intent/action streams and immutable view state."),
    MVVM("Model-View-ViewModel (MVVM)", "ViewModel state hoisting with StateFlow/LiveData and UI view binding."),
    MVP("Model-View-Presenter (MVP)", "Presenter contract interface separating UI logic from Activity/Fragment view."),
    CLEAN_ARCHITECTURE("Clean Architecture", "Separation of Domain, Data, and Presentation layers with dependency inversion."),
    LAYERED("Layered Architecture", "Separation of UI, Service, and Persistence layers."),
    MONOLITHIC("Monolithic Architecture", "Combined UI and business logic in single activity/class."),
}

/** Pattern compliance evaluation record. */
data class PatternComplianceCheck(
    val pattern: ArchitecturePattern,
    val isCompliant: Boolean,
    val complianceScore: Int,
    val matchedElements: List<String> = emptyList(),
    val missingElements: List<String> = emptyList(),
    val violations: List<String> = emptyList(),
)

/** Comprehensive Architecture & Topology Health Report. */
data class ArchitectureHealthReport(
    val primaryPattern: ArchitecturePattern,
    val detectedPatterns: List<ArchitecturePattern>,
    val patternComplianceMap: Map<ArchitecturePattern, PatternComplianceCheck>,
    val detectedModules: List<Map<String, String>> = emptyList(),
    val neededComponents: List<String> = emptyList(),
    val redundantComponents: List<String> = emptyList(),
    val criticalFixesNeeded: List<String> = emptyList(),
    val summary: String,
)

/** Technical capability required to detect a rule violation. */
enum class DetectionMethod(val label: String) {
    STATIC("Static AST / Pattern Scanning"),
    SEMANTIC("Semantic Symbol & Type Resolution"),
    BUILD("Compiler / Build Artifact Analysis"),
    RUNTIME("Runtime Telemetry / Instrumentation"),
    HISTORICAL("Local Version Control / Git History"),
    HEURISTIC("Structural Heuristic Estimation"),
}

enum class RuleSeverity(val level: Int, val label: String) {
    CRITICAL(5, "CRITICAL"),
    HIGH(4, "HIGH"),
    MEDIUM(3, "MEDIUM"),
    LOW(2, "LOW"),
    INFO(1, "INFO"),
}

enum class RuleConfidence(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
}

enum class RecommendationAction(val label: String) {
    CREATE("Create File"),
    UPDATE("Modify Code"),
    MOVE("Move Location"),
    SPLIT("Decompose Class"),
    MERGE("Merge Components"),
    DELETE("Remove Dead Code"),
    REVIEW("Architecture Review"),
}

/** Immutable metadata definition of a best-practice rule in the catalog. */
data class RuleDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: BestPracticeCategory,
    val subcategory: String,
    val principle: String,
    val version: String = "1.0.0",
    val defaultEnabled: Boolean = true,
    val severity: RuleSeverity = RuleSeverity.MEDIUM,
    val confidence: RuleConfidence = RuleConfidence.HIGH,
    val detectionMethod: DetectionMethod = DetectionMethod.STATIC,
    val supportedLanguages: List<String> = listOf("Kotlin", "Java"),
    val isImplemented: Boolean = true,
    val recommendationCapability: Boolean = true,
    val references: List<String> = emptyList(),
    val limitations: String = "Offline static inspection.",
)

/** Actionable file-level recommendation proposed by the analyzer. */
data class FileRecommendation(
    val action: RecommendationAction,
    val targetFilePath: String,
    val suggestedClassName: String,
    val detectedProblem: String,
    val recommendedChange: String,
    val dependenciesToUpdate: List<String> = emptyList(),
    val rationale: String,
)

/** Individual violation finding reported by rule execution. */
data class BestPracticeFinding(
    val id: String,
    val ruleId: String,
    val title: String,
    val severity: RuleSeverity,
    val confidence: RuleConfidence,
    val category: BestPracticeCategory,
    val explanation: String,
    val evidence: String,
    val filePath: String,
    val symbolName: String? = null,
    val startLine: Int? = null,
    val endLine: Int? = null,
    val recommendation: FileRecommendation? = null,
)

/** Versioned user analysis configuration profile. */
data class AnalysisProfile(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String,
    val selectedArchitecture: String = "Clean Architecture",
    val enabledCategoryNames: Set<String> = BestPracticeCategory.entries.map { it.name }.toSet(),
    val enabledRuleIds: Set<String> = emptySet(),
    val disabledRuleIds: Set<String> = emptySet(),
    val severityThreshold: RuleSeverity = RuleSeverity.INFO,
    val strictness: String = "STANDARD",
    val excludedPaths: List<String> = listOf("build/", "**/generated/**", "**/test/**"),
    val includeTests: Boolean = false,
    val includeGenerated: Boolean = false,
    val isCustom: Boolean = false,
)

/** Custom declarative rule pack import format. */
data class CustomRulePack(
    val packId: String,
    val name: String,
    val version: String,
    val author: String = "Custom",
    val description: String,
    val enabled: Boolean = true,
    val rules: List<DeclarativeRuleSpec> = emptyList(),
)

/** Safe declarative rule specification inside a custom rule pack. */
data class DeclarativeRuleSpec(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val severity: String,
    val patternRegex: String,
    val filePattern: String = "*.kt",
    val explanation: String,
    val recommendation: String,
)

/** Structural stability assessment report. */
data class StabilityAssessmentReport(
    val overallStabilityScore: Int,
    val stabilityRating: String,
    val mutableStateExposures: List<String> = emptyList(),
    val couplingMetrics: Map<String, Int> = emptyMap(),
    val cohesionMetrics: Map<String, Int> = emptyMap(),
    val composeStabilityRating: String = "STABLE",
    val unstableComposables: List<String> = emptyList(),
    val evidence: List<String> = emptyList(),
)

/** Historical Git and change variability report. */
data class VariabilityAssessmentReport(
    val variabilityLevel: String,
    val highChurnFiles: List<Map<String, String>> = emptyList(),
    val coModifiedFilePairs: List<Map<String, String>> = emptyList(),
    val volatileDependencies: List<String> = emptyList(),
    val historyObservationWindow: String = "Local Git history",
    val limitations: String = "Analysis based on available local Git commits.",
)

/** Codebase maintainability report. */
data class MaintainabilityAssessmentReport(
    val maintainabilityScore: Int,
    val complexityScore: Int,
    val duplicateCodeRatio: Float,
    val technicalDebtHours: Float,
    val highComplexitySymbols: List<String> = emptyList(),
    val evidence: List<String> = emptyList(),
)

/** Consolidated output of a Best Practices analysis run. */
data class BestPracticesAnalysisResult(
    val analyzedAtMillis: Long,
    val durationMs: Long,
    val profileName: String,
    val scannedFileCount: Int,
    val totalFindingsCount: Int,
    val findings: List<BestPracticeFinding>,
    val recommendations: List<FileRecommendation>,
    val stabilityReport: StabilityAssessmentReport,
    val variabilityReport: VariabilityAssessmentReport,
    val maintainabilityReport: MaintainabilityAssessmentReport,
    val architectureReport: ArchitectureHealthReport = ArchitectureHealthReport(
        primaryPattern = ArchitecturePattern.CLEAN_ARCHITECTURE,
        detectedPatterns = listOf(ArchitecturePattern.CLEAN_ARCHITECTURE, ArchitecturePattern.MVI),
        patternComplianceMap = emptyMap(),
        summary = "Codebase Architecture Analysis",
    ),
)
