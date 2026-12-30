package com.apptrace.composeplugin

import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * Describes a single analytics SDK event-tracking target to instrument in debug builds.
 *
 * Supports instance and static methods, multiple method descriptors (e.g. across SDK major
 * versions), 2-arg `(name, params)` and 3+-arg `(context, name, params, ...)` signatures via
 * [nameLocalSlot] / [paramsLocalSlot] (expressed for instance methods; automatically adjusted
 * when `ACC_STATIC` is set), and concrete subclass matching via [matchSubclasses].
 */
data class AnalyticsTarget(
    val className: String,
    val methodName: String,
    val methodDescriptor: String,
    val paramsInternalName: String,
    val paramsToStringIsInterface: Boolean = false,
    val metaLabel: String,
    val nameLocalSlot: Int = 1,
    val paramsLocalSlot: Int = 2,
    val extraMethodDescriptors: Set<String> = emptySet(),
    val matchSubclasses: Boolean = false,
) {
    val internalClassName: String
        get() = className.replace(oldChar = '.', newChar = '/')

    val methodDescriptors: Set<String>
        get() = if (extraMethodDescriptors.isEmpty()) {
            setOf(methodDescriptor)
        } else {
            buildSet {
                add(methodDescriptor)
                addAll(extraMethodDescriptors)
            }
        }

    /** Returns true when [descriptor] matches this target's primary or version-compat descriptors. */
    fun matchesDescriptor(descriptor: String): Boolean =
        descriptor == methodDescriptor || descriptor in extraMethodDescriptors
}

/**
 * ASM [ClassVisitor] that instruments popular Android analytics SDKs in debug builds so events
 * automatically appear in AppTrace's **Events** tab with zero host code:
 *
 * - **Firebase Analytics:** `FirebaseAnalytics.logEvent(String, Bundle)`
 * - **Mixpanel:** `MixpanelAPI.track(String, JSONObject, boolean)` (funnel for `track` / `trackMap`)
 * - **Amplitude (Legacy Java SDK):** `AmplitudeClient.logEventAsync(...)` (funnel for all `logEvent` overloads)
 * - **Amplitude (Kotlin SDK):** `Amplitude.track(String, Map, EventOptions)` (funnel for 1/2/3-arg & `track$default`)
 * - **Segment (Java SDK):** `Analytics.track(String, Properties, Options)` (funnel for 1/2/3-arg)
 * - **Segment (Kotlin SDK):** `Analytics.track(String, JsonObject)`
 * - **AppsFlyer:** concrete `AppsFlyerLib` subclass `logEvent(Context, String, Map, AppsFlyerRequestListener)` (v6 & v7)
 * - **CleverTap:** `CleverTapAPI.pushEvent(String, Map)`
 * - **Braze:** `Braze.logCustomEvent(String, BrazeProperties)`
 * - **MoEngage:** `MoEAnalyticsHelper.trackEvent(Context, String, Properties)` (v12–14 `void` & v15+ `MoETask`)
 *
 * Uses `AppTrace.INSTANCE.logEvent(title, subtitle, meta, details)` directly with zero extra local
 * variables and zero changes to AppTrace's public API.
 */
class AnalyticsAutoInjectClassVisitor(
    api: Int,
    nextVisitor: ClassVisitor,
    private val target: AnalyticsTarget = FIREBASE_TARGET,
) : ClassVisitor(api, nextVisitor) {

    constructor(
        api: Int,
        nextVisitor: ClassVisitor,
        targetMethodName: String,
        targetMethodDescriptor: String,
        paramsInternalName: String,
        metaLabel: String,
    ) : this(
        api = api,
        nextVisitor = nextVisitor,
        target = AnalyticsTarget(
            className = "",
            methodName = targetMethodName,
            methodDescriptor = targetMethodDescriptor,
            paramsInternalName = paramsInternalName,
            metaLabel = metaLabel,
        ),
    )

    override fun visitMethod(
        access: Int,
        name: String,
        descriptor: String,
        signature: String?,
        exceptions: Array<out String>?,
    ): MethodVisitor {
        val mv = super.visitMethod(access, name, descriptor, signature, exceptions)
        if ((access and (Opcodes.ACC_ABSTRACT or Opcodes.ACC_NATIVE)) != 0) {
            return mv
        }
        if (name != target.methodName || !target.matchesDescriptor(descriptor)) {
            return mv
        }
        val isStatic = (access and Opcodes.ACC_STATIC) != 0
        val slotOffset = if (isStatic) -1 else 0
        val nameSlot = target.nameLocalSlot + slotOffset
        val paramsSlot = target.paramsLocalSlot + slotOffset
        if (nameSlot < 0 || paramsSlot < 0) {
            return mv
        }
        return LogEventMethodVisitor(
            api = api,
            mv = mv,
            target = target,
            nameSlot = nameSlot,
            paramsSlot = paramsSlot,
        )
    }

    private class LogEventMethodVisitor(
        api: Int,
        mv: MethodVisitor,
        private val target: AnalyticsTarget,
        private val nameSlot: Int,
        private val paramsSlot: Int,
    ) : MethodVisitor(api, mv) {

        override fun visitCode() {
            super.visitCode()
            val nameOkLabel = Label()
            val paramsNullLabel = Label()
            val paramsDoneLabel = Label()

            // Receiver: AppTrace.INSTANCE
            super.visitFieldInsn(
                Opcodes.GETSTATIC,
                APPTRACE_INTERNAL_NAME,
                "INSTANCE",
                "L$APPTRACE_INTERNAL_NAME;",
            )

            // Arg 1 (title): name != null ? name : "event"
            super.visitVarInsn(Opcodes.ALOAD, nameSlot)
            super.visitInsn(Opcodes.DUP)
            super.visitJumpInsn(Opcodes.IFNONNULL, nameOkLabel)
            super.visitInsn(Opcodes.POP)
            super.visitLdcInsn(DEFAULT_EVENT_NAME)
            super.visitLabel(nameOkLabel)

            // Arg 2 (subtitle): params != null ? params.toString() : ""
            super.visitVarInsn(Opcodes.ALOAD, paramsSlot)
            super.visitJumpInsn(Opcodes.IFNULL, paramsNullLabel)
            super.visitVarInsn(Opcodes.ALOAD, paramsSlot)
            super.visitMethodInsn(
                if (target.paramsToStringIsInterface) Opcodes.INVOKEINTERFACE else Opcodes.INVOKEVIRTUAL,
                target.paramsInternalName,
                "toString",
                "()Ljava/lang/String;",
                target.paramsToStringIsInterface,
            )
            super.visitJumpInsn(Opcodes.GOTO, paramsDoneLabel)
            super.visitLabel(paramsNullLabel)
            super.visitLdcInsn("")
            super.visitLabel(paramsDoneLabel)

            // Arg 3 (meta)
            super.visitLdcInsn(target.metaLabel)

            // Arg 4 (details)
            super.visitInsn(Opcodes.ACONST_NULL)

            // AppTrace.INSTANCE.logEvent(title, subtitle, meta, details)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                APPTRACE_INTERNAL_NAME,
                "logEvent",
                APPTRACE_LOG_EVENT_DESCRIPTOR,
                false,
            )
        }
    }

    companion object {
        const val FIREBASE_ANALYTICS_CLASS_NAME = "com.google.firebase.analytics.FirebaseAnalytics"
        const val FIREBASE_ANALYTICS_INTERNAL_NAME = "com/google/firebase/analytics/FirebaseAnalytics"
        const val FIREBASE_LOG_EVENT_METHOD = "logEvent"
        const val FIREBASE_LOG_EVENT_DESCRIPTOR = "(Ljava/lang/String;Landroid/os/Bundle;)V"
        const val BUNDLE_INTERNAL_NAME = "android/os/Bundle"
        const val FIREBASE_META_LABEL = "Firebase Analytics"

        const val MIXPANEL_CLASS_NAME = "com.mixpanel.android.mpmetrics.MixpanelAPI"
        const val MIXPANEL_INTERNAL_NAME = "com/mixpanel/android/mpmetrics/MixpanelAPI"
        const val MIXPANEL_TRACK_METHOD = "track"
        const val MIXPANEL_TRACK_DESCRIPTOR = "(Ljava/lang/String;Lorg/json/JSONObject;)V"
        const val MIXPANEL_TRACK_FUNNEL_DESCRIPTOR = "(Ljava/lang/String;Lorg/json/JSONObject;Z)V"
        const val JSON_OBJECT_INTERNAL_NAME = "org/json/JSONObject"
        const val MIXPANEL_META_LABEL = "Mixpanel"

        // Backwards-compatible aliases
        const val LOG_EVENT_METHOD_NAME = FIREBASE_LOG_EVENT_METHOD
        const val LOG_EVENT_METHOD_DESCRIPTOR = FIREBASE_LOG_EVENT_DESCRIPTOR
        const val ANALYTICS_META_LABEL = FIREBASE_META_LABEL

        const val APPTRACE_INTERNAL_NAME = "com/apptrace/AppTrace"
        const val APPTRACE_LOG_EVENT_DESCRIPTOR =
            "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"
        const val DEFAULT_EVENT_NAME = "event"

        val FIREBASE_TARGET = AnalyticsTarget(
            className = FIREBASE_ANALYTICS_CLASS_NAME,
            methodName = FIREBASE_LOG_EVENT_METHOD,
            methodDescriptor = FIREBASE_LOG_EVENT_DESCRIPTOR,
            paramsInternalName = BUNDLE_INTERNAL_NAME,
            metaLabel = FIREBASE_META_LABEL,
        )

        /**
         * Hooks Mixpanel's canonical protected `track(String, JSONObject, boolean)` funnel so
         * `track(name)`, `track(name, json)`, `trackMap(name, map)`, and automatic events are all
         * captured exactly once.
         */
        val MIXPANEL_TARGET = AnalyticsTarget(
            className = MIXPANEL_CLASS_NAME,
            methodName = MIXPANEL_TRACK_METHOD,
            methodDescriptor = MIXPANEL_TRACK_FUNNEL_DESCRIPTOR,
            paramsInternalName = JSON_OBJECT_INTERNAL_NAME,
            metaLabel = MIXPANEL_META_LABEL,
        )

        /** Hooks Amplitude legacy SDK's canonical `logEventAsync(...)` funnel for all `logEvent` overloads. */
        val AMPLITUDE_LEGACY_TARGET = AnalyticsTarget(
            className = "com.amplitude.api.AmplitudeClient",
            methodName = "logEventAsync",
            methodDescriptor = "(Ljava/lang/String;Lorg/json/JSONObject;Lorg/json/JSONObject;Lorg/json/JSONObject;Lorg/json/JSONObject;Lorg/json/JSONObject;JZ)V",
            paramsInternalName = JSON_OBJECT_INTERNAL_NAME,
            metaLabel = "Amplitude",
        )

        /** Hooks Amplitude Kotlin SDK's 3-arg `track` funnel (covers 1/2/3-arg `@JvmOverloads` & `track$default`). */
        val AMPLITUDE_KOTLIN_TARGET = AnalyticsTarget(
            className = "com.amplitude.core.Amplitude",
            methodName = "track",
            methodDescriptor = "(Ljava/lang/String;Ljava/util/Map;Lcom/amplitude/core/events/EventOptions;)Lcom/amplitude/core/Amplitude;",
            paramsInternalName = "java/lang/Object",
            metaLabel = "Amplitude",
        )

        /** Hooks Segment Java SDK's 3-arg `track` funnel (covers 1/2/3-arg `track` overloads). */
        val SEGMENT_JAVA_TARGET = AnalyticsTarget(
            className = "com.segment.analytics.Analytics",
            methodName = "track",
            methodDescriptor = "(Ljava/lang/String;Lcom/segment/analytics/Properties;Lcom/segment/analytics/Options;)V",
            paramsInternalName = "java/lang/Object",
            metaLabel = "Segment",
        )

        val SEGMENT_KOTLIN_TARGET = AnalyticsTarget(
            className = "com.segment.analytics.kotlin.core.Analytics",
            methodName = "track",
            methodDescriptor = "(Ljava/lang/String;Lkotlinx/serialization/json/JsonObject;)V",
            paramsInternalName = "java/lang/Object",
            metaLabel = "Segment",
        )

        /**
         * `AppsFlyerLib.logEvent` is abstract, so this target matches concrete subclasses and hooks
         * the 4-arg listener funnel across both AppsFlyer SDK v6 and v7.
         */
        val APPSFLYER_TARGET = AnalyticsTarget(
            className = "com.appsflyer.AppsFlyerLib",
            methodName = "logEvent",
            methodDescriptor = "(Landroid/content/Context;Ljava/lang/String;Ljava/util/Map;Lcom/appsflyer/attribution/AppsFlyerRequestListener;)V",
            extraMethodDescriptors = setOf(
                "(Landroid/content/Context;Ljava/lang/String;Ljava/util/Map;Lcom/appsflyer/share/attribution/AppsFlyerRequestListener;)V",
            ),
            paramsInternalName = "java/lang/Object",
            metaLabel = "AppsFlyer",
            nameLocalSlot = 2,
            paramsLocalSlot = 3,
            matchSubclasses = true,
        )

        val CLEVERTAP_TARGET = AnalyticsTarget(
            className = "com.clevertap.android.sdk.CleverTapAPI",
            methodName = "pushEvent",
            methodDescriptor = "(Ljava/lang/String;Ljava/util/Map;)V",
            paramsInternalName = "java/lang/Object",
            metaLabel = "CleverTap",
        )

        val BRAZE_TARGET = AnalyticsTarget(
            className = "com.braze.Braze",
            methodName = "logCustomEvent",
            methodDescriptor = "(Ljava/lang/String;Lcom/braze/models/outgoing/BrazeProperties;)V",
            paramsInternalName = "java/lang/Object",
            metaLabel = "Braze",
        )

        /** Hooks MoEngage `trackEvent` across SDK v12–14 (`void`) and v15+ (`MoETask`). */
        val MOENGAGE_TARGET = AnalyticsTarget(
            className = "com.moengage.core.analytics.MoEAnalyticsHelper",
            methodName = "trackEvent",
            methodDescriptor = "(Landroid/content/Context;Ljava/lang/String;Lcom/moengage/core/Properties;)Lcom/moengage/core/task/MoETask;",
            extraMethodDescriptors = setOf(
                "(Landroid/content/Context;Ljava/lang/String;Lcom/moengage/core/Properties;)V",
            ),
            paramsInternalName = "java/lang/Object",
            metaLabel = "MoEngage",
            nameLocalSlot = 2,
            paramsLocalSlot = 3,
        )

        /** Lookup table of all supported analytics SDK targets keyed by fully-qualified class name. */
        val ALL_TARGETS: Map<String, AnalyticsTarget> = listOf(
            FIREBASE_TARGET,
            MIXPANEL_TARGET,
            AMPLITUDE_LEGACY_TARGET,
            AMPLITUDE_KOTLIN_TARGET,
            SEGMENT_JAVA_TARGET,
            SEGMENT_KOTLIN_TARGET,
            APPSFLYER_TARGET,
            CLEVERTAP_TARGET,
            BRAZE_TARGET,
            MOENGAGE_TARGET,
        ).associateBy { it.className }

        private val SUBCLASS_TARGETS: List<AnalyticsTarget> =
            ALL_TARGETS.values.filter { it.matchSubclasses }

        /**
         * Resolves the matching [AnalyticsTarget] for [className], including concrete subclasses
         * of abstract SDK entry points (such as `com.appsflyer.AppsFlyerLib`).
         */
        fun findTarget(
            className: String,
            superClasses: List<String> = emptyList(),
        ): AnalyticsTarget? {
            ALL_TARGETS[className]?.let { return it }
            if (superClasses.isEmpty()) return null
            return SUBCLASS_TARGETS.firstOrNull { target -> target.className in superClasses }
        }
    }
}
