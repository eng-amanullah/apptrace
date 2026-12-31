package com.apptrace.sample.model

/** Visual tone for the status badge shown beside each sample test case row. */
enum class SampleBadgeTone {
    PRIMARY,
    SUCCESS,
    INFO,
    WARNING,
    ERROR,
    NEUTRAL,
}

/** Definition of a single runnable showcase case inside the sample app. */
data class SampleTestCaseSpec(
    val id: String,
    val category: SampleCategory,
    val badge: String,
    val tone: SampleBadgeTone,
    val title: String,
    val subtitle: String,
    val actionLabel: String = "Run",
    val expectsError: Boolean = false,
)
