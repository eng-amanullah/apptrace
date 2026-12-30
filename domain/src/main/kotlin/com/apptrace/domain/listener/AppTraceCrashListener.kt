package com.apptrace.domain.listener

import com.apptrace.domain.model.TraceEvent

/**
 * Listener interface for receiving callbacks when a crash is recorded by AppTrace.
 *
 * Implement this interface to export crash details to external error monitoring
 * services or custom backend APIs.
 */
fun interface AppTraceCrashListener {
    /**
     * Called whenever a crash is captured (either automatically by uncaught exception handler
     * or manually via crash logging APIs).
     *
     * @param throwable The uncaught or logged exception.
     * @param event The [TraceEvent] created for this crash, containing stack trace, timestamp, and details.
     */
    fun onCrash(throwable: Throwable, event: TraceEvent)
}
