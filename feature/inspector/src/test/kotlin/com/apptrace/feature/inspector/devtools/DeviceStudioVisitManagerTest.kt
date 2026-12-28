package com.apptrace.feature.inspector.devtools

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch

class DeviceStudioVisitManagerTest {
    @Before
    fun setUp() {
        DeviceStudioVisitManager.clearHistory()
        DeviceStudioVisitManager.retention = DeviceStudioVisitRetention()
    }

    @After
    fun tearDown() {
        DeviceStudioVisitManager.clearHistory()
        DeviceStudioVisitManager.retention = DeviceStudioVisitRetention()
    }

    @Test
    fun beginIsIdempotentUntilVisitIsFinished() {
        val first = DeviceStudioVisitManager.begin("profiler", nowMillis = 100L)
        val duplicate = DeviceStudioVisitManager.begin("profiler", nowMillis = 200L)

        assertSame(first, duplicate)
        assertEquals(100L, duplicate.startedAtMillis)
    }

    @Test
    fun reopeningCreatesFreshVisitAndPreservesNewestFirstHistory() {
        val first = DeviceStudioVisitManager.begin("logcat", nowMillis = 10L)
        DeviceStudioVisitManager.finish("logcat", first.visitId, mapOf("lines" to "4"), nowMillis = 20L)
        val second = DeviceStudioVisitManager.begin("logcat", nowMillis = 30L)

        assertNotEquals(first.visitId, second.visitId)
        assertEquals(2, second.visitNumber)
        assertEquals(listOf(first.visitId), DeviceStudioVisitManager.completed("logcat").map { it.visitId })
    }

    @Test
    fun clearHistoryKeepsActiveVisitAndRetentionEvictsOldestCompletedVisits() {
        DeviceStudioVisitManager.retention = DeviceStudioVisitRetention(
            defaultCompletedVisits = 2,
            completedVisitsByTool = mapOf("lifecycle" to 2),
        )
        val ids = (1L..3L).map { startedAt ->
            val visit = DeviceStudioVisitManager.begin("lifecycle", nowMillis = startedAt)
            DeviceStudioVisitManager.finish("lifecycle", visit.visitId, nowMillis = startedAt + 1L)
            visit.visitId
        }
        val active = DeviceStudioVisitManager.begin("lifecycle", nowMillis = 10L)

        assertEquals(listOf(ids[2], ids[1]), DeviceStudioVisitManager.completed("lifecycle").map { it.visitId })
        DeviceStudioVisitManager.clearHistory("lifecycle")
        assertEquals(active.visitId, DeviceStudioVisitManager.active("lifecycle")?.visitId)
        assertTrue(DeviceStudioVisitManager.completed("lifecycle").isEmpty())
    }

    @Test
    fun concurrentBeginCallbacksReturnOneActiveVisit() {
        val ready = CountDownLatch(8)
        val start = CountDownLatch(1)
        val visits = Collections.synchronizedList(mutableListOf<DeviceStudioVisit>())
        val workers = (0 until 8).map {
            Thread {
                ready.countDown()
                start.await()
                visits += DeviceStudioVisitManager.begin("concurrent", nowMillis = 100L)
            }.apply { start() }
        }
        ready.await()
        start.countDown()
        workers.forEach(Thread::join)

        assertEquals(8, visits.size)
        assertTrue(visits.all { it.visitId == visits.first().visitId })
        assertEquals(1, DeviceStudioVisitManager.visits.value.count { it.toolKey == "concurrent" })
    }

    @Test
    fun finishRejectsWrongVisitIdAndClampsEndTime() {
        val visit = DeviceStudioVisitManager.begin("recomposition", nowMillis = 100L)
        assertNull(DeviceStudioVisitManager.finish("recomposition", "wrong", nowMillis = 50L))

        val completed = DeviceStudioVisitManager.finish("recomposition", visit.visitId, nowMillis = 50L)
        assertEquals(100L, completed?.endedAtMillis)
        assertEquals(DeviceStudioVisitStatus.COMPLETED, completed?.status)
    }
}
