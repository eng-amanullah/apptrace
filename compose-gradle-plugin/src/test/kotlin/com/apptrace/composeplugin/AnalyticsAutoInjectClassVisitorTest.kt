package com.apptrace.composeplugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

class AnalyticsAutoInjectClassVisitorTest {

    @Test
    fun instrumentsOnlyLogEventMethodAndCallsAppTraceLogEvent() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_FINAL,
            AnalyticsAutoInjectClassVisitor.FIREBASE_ANALYTICS_INTERNAL_NAME,
            null,
            "java/lang/Object",
            null,
        )

        // 1) logEvent(String, Bundle) -> MUST be instrumented
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.LOG_EVENT_METHOD_NAME,
            AnalyticsAutoInjectClassVisitor.LOG_EVENT_METHOD_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 3)
            visitEnd()
        }

        // 2) Other method -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            "setUserId",
            "(Ljava/lang/String;)V",
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 2)
            visitEnd()
        }
        cw.visitEnd()

        val result = transformAndInspect(
            classBytes = cw.toByteArray(),
            target = AnalyticsAutoInjectClassVisitor.FIREBASE_TARGET,
        )

        val logEventCalls = result.callsByMethod["logEvent"].orEmpty()
        assertTrue(
            logEventCalls.contains(
                "${AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.logEvent${AnalyticsAutoInjectClassVisitor.APPTRACE_LOG_EVENT_DESCRIPTOR}",
            ),
        )
        assertTrue(
            logEventCalls.contains(
                "${AnalyticsAutoInjectClassVisitor.BUNDLE_INTERNAL_NAME}.toString()Ljava/lang/String;",
            ),
        )
        assertTrue(
            result.ldcByMethod["logEvent"].orEmpty().contains(AnalyticsAutoInjectClassVisitor.ANALYTICS_META_LABEL),
        )
        assertEquals(emptyList<String>(), result.callsByMethod["setUserId"].orEmpty())
    }

    @Test
    fun instrumentsMixpanelCanonicalFunnelMethodWithJsonObjectToString() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_INTERNAL_NAME,
            null,
            "java/lang/Object",
            null,
        )

        // Canonical protected funnel: track(String, JSONObject, boolean)
        cw.visitMethod(
            Opcodes.ACC_PROTECTED,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_METHOD,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_FUNNEL_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 4)
            visitEnd()
        }

        // Public delegator: track(String, JSONObject) must NOT be double-instrumented
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_METHOD,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 3)
            visitEnd()
        }
        cw.visitEnd()

        val result = transformAndInspect(
            classBytes = cw.toByteArray(),
            target = AnalyticsAutoInjectClassVisitor.MIXPANEL_TARGET,
        )

        val funnelKey = "track${AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_FUNNEL_DESCRIPTOR}"
        val publicKey = "track${AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_DESCRIPTOR}"

        assertTrue(
            result.callsBySignature[funnelKey].orEmpty().contains(
                "${AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.logEvent${AnalyticsAutoInjectClassVisitor.APPTRACE_LOG_EVENT_DESCRIPTOR}",
            ),
        )
        assertTrue(
            result.callsBySignature[funnelKey].orEmpty().contains(
                "${AnalyticsAutoInjectClassVisitor.JSON_OBJECT_INTERNAL_NAME}.toString()Ljava/lang/String;",
            ),
        )
        assertTrue(result.ldcBySignature[funnelKey].orEmpty().contains(AnalyticsAutoInjectClassVisitor.MIXPANEL_META_LABEL))
        assertEquals(emptyList<String>(), result.callsBySignature[publicKey].orEmpty())
    }

    @Test
    fun instrumentsAllRegisteredAnalyticsTargetsAndAllVersionDescriptors() {
        AnalyticsAutoInjectClassVisitor.ALL_TARGETS.values.forEach { target ->
            target.methodDescriptors.forEach { descriptor ->
                val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
                cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, target.internalClassName, null, "java/lang/Object", null)
                val isVoid = descriptor.endsWith(")V")
                cw.visitMethod(
                    Opcodes.ACC_PUBLIC,
                    target.methodName,
                    descriptor,
                    null,
                    null,
                ).apply {
                    visitCode()
                    if (isVoid) {
                        visitInsn(Opcodes.RETURN)
                    } else {
                        visitInsn(Opcodes.ACONST_NULL)
                        visitInsn(Opcodes.ARETURN)
                    }
                    visitMaxs(1, target.paramsLocalSlot + 6)
                    visitEnd()
                }
                cw.visitEnd()

                val result = transformAndInspect(classBytes = cw.toByteArray(), target = target)
                val key = "${target.methodName}$descriptor"

                assertTrue(
                    "Expected logEvent call for ${target.className}.$key",
                    result.callsBySignature[key].orEmpty().any {
                        it.startsWith("${AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.logEvent")
                    },
                )
                assertTrue(
                    "Expected meta label '${target.metaLabel}' for ${target.className}.$key",
                    result.ldcBySignature[key].orEmpty().contains(target.metaLabel),
                )
                assertTrue(
                    "Expected name slot ${target.nameLocalSlot} for ${target.className}.$key",
                    result.loadedSlotsBySignature[key].orEmpty().contains(target.nameLocalSlot),
                )
                assertTrue(
                    "Expected params slot ${target.paramsLocalSlot} for ${target.className}.$key",
                    result.loadedSlotsBySignature[key].orEmpty().contains(target.paramsLocalSlot),
                )
            }
        }
    }

    @Test
    fun adjustsSlotsForStaticMethodsAndSkipsAbstractMethods() {
        val target = AnalyticsAutoInjectClassVisitor.MOENGAGE_TARGET
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, target.internalClassName, null, "java/lang/Object", null)

        // Static method: Context=0, String=1, Properties=2
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC,
            target.methodName,
            target.methodDescriptor,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.ACONST_NULL)
            visitInsn(Opcodes.ARETURN)
            visitMaxs(1, 3)
            visitEnd()
        }

        // Abstract method must be skipped without error
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_ABSTRACT,
            target.methodName,
            "(Landroid/content/Context;Ljava/lang/String;Lcom/moengage/core/Properties;)V",
            null,
            null,
        ).visitEnd()
        cw.visitEnd()

        val result = transformAndInspect(classBytes = cw.toByteArray(), target = target)
        val staticKey = "${target.methodName}${target.methodDescriptor}"
        val abstractKey = "${target.methodName}(Landroid/content/Context;Ljava/lang/String;Lcom/moengage/core/Properties;)V"

        assertTrue(result.loadedSlotsBySignature[staticKey].orEmpty().contains(1))
        assertTrue(result.loadedSlotsBySignature[staticKey].orEmpty().contains(2))
        assertEquals(emptyList<String>(), result.callsBySignature[abstractKey].orEmpty())
    }

    @Test
    fun findTargetResolvesAppsFlyerSubclassesOnlyWhenDeclared() {
        assertNotNull(
            AnalyticsAutoInjectClassVisitor.findTarget(
                className = "com.appsflyer.internal.AFb1rSDK",
                superClasses = listOf("com.appsflyer.AppsFlyerLib", "java.lang.Object"),
            ),
        )
        assertNull(
            AnalyticsAutoInjectClassVisitor.findTarget(
                className = "com.example.RandomHelper",
                superClasses = listOf("java.lang.Object"),
            ),
        )
    }

    private fun transformAndInspect(
        classBytes: ByteArray,
        target: AnalyticsTarget,
    ): InspectResult {
        val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        ClassReader(classBytes).accept(
            AnalyticsAutoInjectClassVisitor(
                api = Opcodes.ASM9,
                nextVisitor = transformedCw,
                target = target,
            ),
            0,
        )

        val callsByMethod = mutableMapOf<String, MutableList<String>>()
        val ldcByMethod = mutableMapOf<String, MutableList<String>>()
        val callsBySignature = mutableMapOf<String, MutableList<String>>()
        val ldcBySignature = mutableMapOf<String, MutableList<String>>()
        val loadedSlotsBySignature = mutableMapOf<String, MutableList<Int>>()

        ClassReader(transformedCw.toByteArray()).accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): MethodVisitor {
                    val key = "$name$descriptor"
                    val mCalls = callsByMethod.getOrPut(name) { mutableListOf() }
                    val mLdcs = ldcByMethod.getOrPut(name) { mutableListOf() }
                    val sCalls = callsBySignature.getOrPut(key) { mutableListOf() }
                    val sLdcs = ldcBySignature.getOrPut(key) { mutableListOf() }
                    val sSlots = loadedSlotsBySignature.getOrPut(key) { mutableListOf() }
                    return object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitVarInsn(opcode: Int, varIndex: Int) {
                            if (opcode == Opcodes.ALOAD) sSlots.add(varIndex)
                        }

                        override fun visitLdcInsn(value: Any?) {
                            if (value is String) {
                                mLdcs.add(value)
                                sLdcs.add(value)
                            }
                        }

                        override fun visitMethodInsn(
                            opcode: Int,
                            owner: String?,
                            mName: String?,
                            mDesc: String?,
                            isInterface: Boolean,
                        ) {
                            val formatted = "$owner.$mName$mDesc"
                            mCalls.add(formatted)
                            sCalls.add(formatted)
                        }
                    }
                }
            },
            0,
        )
        return InspectResult(
            callsByMethod = callsByMethod,
            ldcByMethod = ldcByMethod,
            callsBySignature = callsBySignature,
            ldcBySignature = ldcBySignature,
            loadedSlotsBySignature = loadedSlotsBySignature,
        )
    }

    private data class InspectResult(
        val callsByMethod: Map<String, List<String>>,
        val ldcByMethod: Map<String, List<String>>,
        val callsBySignature: Map<String, List<String>>,
        val ldcBySignature: Map<String, List<String>>,
        val loadedSlotsBySignature: Map<String, List<Int>>,
    )
}
