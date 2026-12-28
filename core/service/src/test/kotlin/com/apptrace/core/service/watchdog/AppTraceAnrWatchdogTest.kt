package com.apptrace.core.service.watchdog

import org.junit.Test

class AppTraceAnrWatchdogTest {

    @Test
    fun watchdogStartAndStopAreIdempotent() {
        val watchdog = AppTraceAnrWatchdog(
            thresholdMsProvider = { 5000L },
            onAnr = { _, _ -> },
        )

        // Multiple starts should not throw or create extra threads
        watchdog.start()
        watchdog.start()

        // Multiple stops should gracefully complete
        watchdog.stop()
        watchdog.stop()
    }
}
