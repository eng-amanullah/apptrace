package com.apptrace

import com.apptrace.domain.listener.AppTraceCrashListener
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class AppTraceCrashListenerTest {

    @Before
    fun setUp() {
        AppTrace.shutdown(clearData = true)
    }

    @After
    fun tearDown() {
        AppTrace.shutdown(clearData = true)
    }

    @Test
    fun setOnCrashListener_receivesCallbackWhenCrashIsLogged() {
        var capturedThrowable: Throwable? = null
        var capturedEvent: TraceEvent? = null

        AppTrace.setOnCrashListener { throwable, event ->
            capturedThrowable = throwable
            capturedEvent = event
        }

        val testException = IllegalStateException("Test crash for custom API")
        AppTrace.logCrash(testException, subtitle = "MainThread", meta = "CustomCrash")

        assertNotNull(capturedThrowable)
        assertEquals("Test crash for custom API", capturedThrowable?.message)
        assertNotNull(capturedEvent)
        assertEquals(TraceEventType.CRASH, capturedEvent?.type)
        assertEquals("CustomCrash", capturedEvent?.meta)
        assertTrue(capturedEvent?.stackTrace?.contains("IllegalStateException") == true)
    }

    @Test
    fun setOnCrashListener_nullUnregistersListener() {
        var called = false
        AppTrace.setOnCrashListener { _, _ -> called = true }
        AppTrace.setOnCrashListener(null)

        AppTrace.logCrash(RuntimeException("Should not trigger callback"))

        assertTrue(!called)
    }

    @Test
    fun listenerException_handledSafelyWithoutInterruptingAppTrace() {
        val throwInCallback = AtomicBoolean(false)
        AppTrace.setOnCrashListener { _, _ ->
            throwInCallback.set(true)
            throw RuntimeException("Error inside user's crash API reporter")
        }

        val crash = IllegalArgumentException("Original crash")
        // Should not throw or crash AppTrace
        AppTrace.logCrash(crash)

        assertTrue(throwInCallback.get())
        assertEquals(1, AppTrace.container.eventRepository.events.value.size)
    }

    @Test
    fun init_registersCrashListener() {
        var capturedEvent: TraceEvent? = null
        val listener = AppTraceCrashListener { _, event ->
            capturedEvent = event
        }

        AppTrace.setOnCrashListener(listener)
        AppTrace.logCrash(RuntimeException("Crash after init listener"))

        assertNotNull(capturedEvent)
        assertEquals(TraceEventType.CRASH, capturedEvent?.type)
    }
}
