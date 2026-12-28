package com.apptrace.data.bestpractices

import com.apptrace.domain.bestpractices.BestPracticeFinding
import com.apptrace.domain.bestpractices.RuleDefinition

/** Contract implemented by each analyzer rule. */
interface RuleEvaluator {
    val definition: RuleDefinition

    fun evaluate(
        filePath: String,
        content: String,
        allSources: Map<String, String>,
    ): List<BestPracticeFinding>
}
