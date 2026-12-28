package com.apptrace.data.bestpractices.rules

import com.apptrace.data.bestpractices.RuleEvaluator
import com.apptrace.domain.bestpractices.BestPracticeCategory
import com.apptrace.domain.bestpractices.BestPracticeFinding
import com.apptrace.domain.bestpractices.DetectionMethod
import com.apptrace.domain.bestpractices.FileRecommendation
import com.apptrace.domain.bestpractices.RecommendationAction
import com.apptrace.domain.bestpractices.RuleConfidence
import com.apptrace.domain.bestpractices.RuleDefinition
import com.apptrace.domain.bestpractices.RuleSeverity

private fun makeFindingId(ruleId: String, filePath: String, lineIndex: Int): String {
    val pathHash = filePath.hashCode().toString().replace("-", "n")
    return "finding-${ruleId.lowercase()}-$pathHash-$lineIndex"
}

/** Evaluator for hardcoded API keys / secrets. */
internal class HardcodedSecretsRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "SEC-001",
        name = "Hardcoded Secrets & API Keys",
        description = "Detects hardcoded API keys, tokens, or passwords stored as string literals in source code.",
        category = BestPracticeCategory.SECURITY_PRIVACY,
        subcategory = "Secrets Management",
        principle = "OWASP MASVS MSTG-STORAGE-14",
        severity = RuleSeverity.CRITICAL,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
        references = listOf("https://mobile-security.owasp.org/MASVS/06-MASVS-STORAGE/"),
    )

    private val secretRegex = Regex(
        pattern = """(?i)(api[_-]?key|secret[_-]?key|password|bearer\s+[a-z0-9\._\-]+|private[_-]?key)\s*=\s*"[A-Za-z0-9_\-\.=]{6,}"""",
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (secretRegex.containsMatchIn(line) && !line.contains("BuildConfig") && !line.contains("mock")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Hardcoded Sensitive Secret Detected",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Hardcoded secrets in source files can be decompiled or extracted from APK artifacts.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "BuildConfig / EncryptedSharedPreferences",
                            detectedProblem = "Plaintext secret embedded in code",
                            recommendedChange = "Inject secret via BuildConfig, Gradle local.properties, or Android Keystore.",
                            dependenciesToUpdate = listOf("local.properties", "build.gradle.kts"),
                            rationale = "Prevents credential leak in version control or decompiled binaries.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for insecure HTTP cleartext URLs. */
internal class InsecureNetworkRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "SEC-004",
        name = "Insecure HTTP Cleartext Transport",
        description = "Detects unencrypted HTTP URLs exposed in application code.",
        category = BestPracticeCategory.SECURITY_PRIVACY,
        subcategory = "Network Security",
        principle = "OWASP MASVS MSTG-NETWORK-1",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
        references = listOf("https://developer.android.com/training/articles/security-config"),
    )

    private val httpRegex = Regex(pattern = """"http://[a-zA-Z0-9\.-]+""")

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (httpRegex.containsMatchIn(line) && !line.contains("localhost") && !line.contains("127.0.0.1") && !line.contains("example.com")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Unencrypted HTTP URL Connection",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Cleartext HTTP requests are vulnerable to Man-in-the-Middle (MitM) eavesdropping.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "HTTPS URL Endpoint",
                            detectedProblem = "Cleartext HTTP URL used",
                            recommendedChange = "Upgrade endpoint scheme from http:// to https://.",
                            rationale = "Ensures transport-layer TLS encryption.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for Force Unwrapping (!!). */
internal class KotlinNullSafetyRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "KOTLIN-001",
        name = "Avoid Force Unwrapping (!!)",
        description = "Detects usage of double-exclamation operator (!!) which can throw NullPointerException at runtime.",
        category = BestPracticeCategory.KOTLIN_QUALITY,
        subcategory = "Null Safety",
        principle = "Kotlin Null Safety Guidelines",
        severity = RuleSeverity.MEDIUM,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (line.contains("!!") && !line.trimStart().startsWith("//")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Unsafe Force Unwrap Operator (!!)",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Using !! circumvents Kotlin's compile-time null safety and risks NullPointerException crashes.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "Safe Call / Elvis Operator",
                            detectedProblem = "Force unwrap risks NullPointerException",
                            recommendedChange = "Replace !! with safe call ?. or elvis operator ?: or requireNotNull().",
                            rationale = "Guarantees safe runtime handling without crashing.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for Mutable State Exposure in Kotlin/MVI. */
internal class MutableStateExposureRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "KOTLIN-002",
        name = "Exposed Mutable State Property",
        description = "Detects public exposure of MutableStateFlow, MutableLiveData, or MutableList instead of read-only interfaces.",
        category = BestPracticeCategory.KOTLIN_QUALITY,
        subcategory = "Immutability & Encapsulation",
        principle = "Single Source of Truth / Encapsulation",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    private val mutableExpoRegex = Regex(pattern = """val\s+[a-zA-Z0-9_]+\s*:\s*(MutableStateFlow|MutableLiveData|MutableList)""")

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (mutableExpoRegex.containsMatchIn(line) && !line.contains("private") && !line.contains("protected")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Public Exposure of Mutable State",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Exposing mutable state allows external callers to mutate state directly, breaking Unidirectional Data Flow.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "StateFlow / LiveData Read-Only View",
                            detectedProblem = "Public MutableStateFlow/MutableLiveData property",
                            recommendedChange = "Make property private and expose read-only StateFlow via .asStateFlow().",
                            rationale = "Preserves state ownership and encapsulation inside the ViewModel/Store.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for God Class / Oversized Files. */
internal class GodClassRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "SOLID-001",
        name = "Single Responsibility / Oversized Class",
        description = "Detects classes exceeding 400 lines of code, which violates the Single Responsibility Principle.",
        category = BestPracticeCategory.SOLID_PRINCIPLES,
        subcategory = "Single Responsibility",
        principle = "SOLID - Single Responsibility Principle",
        severity = RuleSeverity.MEDIUM,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val lines = content.lines()
        if (lines.size > 400) {
            val fileName = filePath.substringAfterLast('/')
            return listOf(
                BestPracticeFinding(
                    id = makeFindingId(definition.id, filePath, 1),
                    ruleId = definition.id,
                    title = "Oversized File Exceeds Responsibility Threshold ($lines lines)",
                    severity = definition.severity,
                    confidence = definition.confidence,
                    category = definition.category,
                    explanation = "A file with ${lines.size} lines likely has multiple distinct responsibilities.",
                    evidence = "Total line count: ${lines.size} lines in $fileName",
                    filePath = filePath,
                    startLine = 1,
                    endLine = lines.size,
                    recommendation = FileRecommendation(
                        action = RecommendationAction.SPLIT,
                        targetFilePath = filePath,
                        suggestedClassName = "${fileName.substringBeforeLast(".")}UseCase / Component",
                        detectedProblem = "Class is doing too much (${lines.size} lines)",
                        recommendedChange = "Decompose into separate single-responsibility classes or domain UseCases.",
                        rationale = "Improves readability, maintainability, and testability.",
                    ),
                ),
            )
        }
        return emptyList()
    }
}

/** Evaluator for Clean Architecture Boundary (Domain depending on UI/Android). */
internal class DomainBoundaryRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "ARCH-003",
        name = "Clean Architecture Layer Boundary",
        description = "Detects domain models or UseCases importing Android UI, Views, or Compose dependencies.",
        category = BestPracticeCategory.ARCHITECTURE,
        subcategory = "Layer Separation",
        principle = "Clean Architecture - Dependency Rule",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        if (!filePath.contains("/domain/") && !filePath.contains("Domain")) return emptyList()
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (line.startsWith("import android.view.") || line.startsWith("import androidx.compose.") || line.startsWith("import android.widget.")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Domain Layer Imports Framework/UI Dependency",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "The Domain layer must be framework-agnostic Kotlin without Android UI or Compose dependencies.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.MOVE,
                            targetFilePath = filePath,
                            suggestedClassName = "Pure Kotlin Domain Model",
                            detectedProblem = "Framework UI import inside domain class",
                            recommendedChange = "Remove UI dependency from domain layer or move component to feature/UI module.",
                            rationale = "Keeps core business logic 100% reusable and unit-testable without Android framework.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for ViewModel holding Context / View references. */
internal class ViewModelContextLeakRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "ANDROID-002",
        name = "ViewModel Storing Context or View",
        description = "Detects Activity, Context, or View fields held inside a ViewModel, causing memory leaks across configuration changes.",
        category = BestPracticeCategory.ANDROID_BEST_PRACTICES,
        subcategory = "Lifecycle Safety",
        principle = "Android ViewModel Architecture Guidance",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    private val viewRefRegex = Regex(pattern = """(val|var)\s+[a-zA-Z0-9_]+\s*:\s*(Activity|Context|View|Fragment|TextView|ImageView|Button)""")

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        if (!content.contains("ViewModel")) return emptyList()
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (viewRefRegex.containsMatchIn(line) && !line.contains("ApplicationContext")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "ViewModel Stores Activity/Context Reference",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "ViewModels outlive Activity instances across rotation. Holding Context in ViewModel leaks Activity.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "AndroidViewModel / Resource Provider",
                            detectedProblem = "Context/View reference held in ViewModel field",
                            recommendedChange = "Use AndroidViewModel for Application context or pass string resource IDs to UI.",
                            rationale = "Prevents memory leaks across activity lifecycle recreation.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for Compose Composable creating ViewModel directly inside Composable. */
internal class ComposeStateHoistingRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "COMPOSE-002",
        name = "Composable Instantiating ViewModel Directly",
        description = "Detects low-level Composable functions constructing ViewModel instances directly instead of hoisting state.",
        category = BestPracticeCategory.COMPOSE_QUALITY,
        subcategory = "State Hoisting",
        principle = "Jetpack Compose State Hoisting Guidelines",
        severity = RuleSeverity.MEDIUM,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    private val directVmCtor = Regex(pattern = """fun\s+[A-Z][a-zA-Z0-9_]*\s*\(.*viewModel\s*:\s*[A-Z][a-zA-Z0-9_]*\s*=\s*[A-Z][a-zA-Z0-9_]*\(\)""")

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (directVmCtor.containsMatchIn(line)) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "Composable Instantiates ViewModel Directly",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Directly constructing ViewModels inside composables breaks previewability, testability, and state hoisting.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "Stateless Composable + Screen Wrapper",
                            detectedProblem = "Direct ViewModel instantiation in composable parameters",
                            recommendedChange = "Hoist state to Screen-level Composable and pass state data class and lambda callbacks to UI.",
                            rationale = "Enables Compose Previews, UI tests, and clear unidirectional data flow.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for Unhandled Catch Blocks / Swallowed Exceptions. */
internal class SwallowedExceptionRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "ERR-001",
        name = "Empty / Swallowed Catch Block",
        description = "Detects catch blocks with empty body or single comment that swallow exceptions silently.",
        category = BestPracticeCategory.ERROR_HANDLING,
        subcategory = "Exception Safety",
        principle = "Fail-Fast / Observability",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        val lines = content.lines()
        for (i in 0 until lines.size - 1) {
            val line = lines[i].trim()
            if (line.startsWith("catch") && (lines[i + 1].trim() == "}" || lines[i + 1].trim().startsWith("//"))) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, i + 1),
                        ruleId = definition.id,
                        title = "Empty Exception Catch Block",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "Swallowing exceptions silently hides unexpected failures and makes debugging difficult.",
                        evidence = "${lines[i].trim()}\n${lines[i + 1].trim()}",
                        filePath = filePath,
                        startLine = i + 1,
                        endLine = i + 2,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "Error Logging / Recovery Strategy",
                            detectedProblem = "Swallowed exception in catch block",
                            recommendedChange = "Log exception via AppTrace/Logcat or handle recovery strategy explicitly.",
                            rationale = "Ensures error observability and prevents hidden system failures.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Evaluator for GlobalScope Usage. */
internal class GlobalScopeUsageRule : RuleEvaluator {
    override val definition = RuleDefinition(
        id = "CONC-001",
        name = "Unstructured GlobalScope Coroutine",
        description = "Detects GlobalScope.launch or GlobalScope.async which breaks structured concurrency and risks memory leaks.",
        category = BestPracticeCategory.CONCURRENCY,
        subcategory = "Structured Concurrency",
        principle = "Kotlin Structured Concurrency Guidelines",
        severity = RuleSeverity.HIGH,
        confidence = RuleConfidence.HIGH,
        detectionMethod = DetectionMethod.STATIC,
    )

    override fun evaluate(filePath: String, content: String, allSources: Map<String, String>): List<BestPracticeFinding> {
        val findings = mutableListOf<BestPracticeFinding>()
        content.lines().forEachIndexed { index, line ->
            if (line.contains("GlobalScope.launch") || line.contains("GlobalScope.async")) {
                findings.add(
                    BestPracticeFinding(
                        id = makeFindingId(definition.id, filePath, index + 1),
                        ruleId = definition.id,
                        title = "GlobalScope Usage Breaks Structured Concurrency",
                        severity = definition.severity,
                        confidence = definition.confidence,
                        category = definition.category,
                        explanation = "GlobalScope coroutines run for application lifetime, risking memory leaks and unhandled cancellations.",
                        evidence = line.trim(),
                        filePath = filePath,
                        startLine = index + 1,
                        endLine = index + 1,
                        recommendation = FileRecommendation(
                            action = RecommendationAction.UPDATE,
                            targetFilePath = filePath,
                            suggestedClassName = "viewModelScope / CoroutineScope(SupervisorJob())",
                            detectedProblem = "GlobalScope used for coroutine launch",
                            recommendedChange = "Use viewModelScope, lifecycleScope, or a scoped SupervisorJob.",
                            rationale = "Ensures automatic coroutine cancellation when host scope is destroyed.",
                        ),
                    ),
                )
            }
        }
        return findings
    }
}

/** Central registry holding built-in rule evaluators. */
object BestPracticesRuleRegistry {
    private val evaluators: List<RuleEvaluator> = listOf(
        HardcodedSecretsRule(),
        InsecureNetworkRule(),
        KotlinNullSafetyRule(),
        MutableStateExposureRule(),
        GodClassRule(),
        DomainBoundaryRule(),
        ViewModelContextLeakRule(),
        ComposeStateHoistingRule(),
        SwallowedExceptionRule(),
        GlobalScopeUsageRule(),
    )

    fun getCatalog(): List<RuleDefinition> = evaluators.map { it.definition }

    fun getEvaluators(): List<RuleEvaluator> = evaluators

    fun findEvaluator(id: String): RuleEvaluator? = evaluators.firstOrNull { it.definition.id == id }
}
