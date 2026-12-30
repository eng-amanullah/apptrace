package com.apptrace;

import com.apptrace.core.config.AppTraceConfig;
import com.apptrace.domain.model.DbStoreType;
import com.apptrace.domain.model.DbTable;
import com.apptrace.domain.model.MockRule;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AppTraceJavaConsumerTest {

    @Test
    public void testJavaConsumerOverloadsAndPublicApiAccess() {
        AppTraceConfig config = new AppTraceConfig();

        AppTrace.INSTANCE.logEvent("java_event");
        AppTrace.INSTANCE.logEvent("java_event", "subtitle");
        AppTrace.INSTANCE.logEvent("java_event", "subtitle", "JavaMeta");
        AppTrace.INSTANCE.logEvent("java_event", "subtitle", "JavaMeta", "details");

        AppTrace.INSTANCE.setOnCrashListener((throwable, event) -> {
            // Java consumer callback verification
        });
        AppTrace.INSTANCE.logCrash(new RuntimeException("Java Exception"));
        AppTrace.INSTANCE.logCrash(new RuntimeException("Java Exception"), "sub");
        AppTrace.INSTANCE.logCrash(new RuntimeException("Java Exception"), "sub", "JavaCrash");

        AppTrace.INSTANCE.logAnr("Main thread stall");
        AppTrace.INSTANCE.logAnr("Main thread stall", 2500L);

        AppTrace.INSTANCE.trackRecomposition("JavaScreen");
        AppTrace.INSTANCE.trackRecomposition("JavaScreen", "Tag");

        AppTrace.INSTANCE.watchLeak(new Object());
        AppTrace.INSTANCE.watchLeak(new Object(), "JavaLeakTest");

        AppTrace.INSTANCE.recordScreen("JavaScreen");
        AppTrace.INSTANCE.recordScreen("JavaScreen", "RESUMED");
        AppTrace.INSTANCE.recordScreen("JavaScreen", "PAUSED", 1500L);

        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");

        MockRule rule = new MockRule("r1", "GET", "/users", 200, 0L, "{}", headers, true);
        AppTrace.INSTANCE.addMockRule(rule);
        AppTrace.INSTANCE.toggleMockRule("r1");
        AppTrace.INSTANCE.removeMockRule("r1");

        DbTable table = new DbTable("test_table", DbStoreType.ROOM, Collections.singletonList("id"), Collections.emptyList(), System.currentTimeMillis(), false);
        AppTrace.INSTANCE.registerDbTable(table);
        AppTrace.INSTANCE.refreshDbTables();
        AppTrace.INSTANCE.clearDbTable("test_table");

        AppTrace.INSTANCE.pruneExpiredLogs();
        AppTrace.INSTANCE.clearAll();
        AppTrace.INSTANCE.shutdown();
        AppTrace.INSTANCE.shutdown(true);

        org.junit.Assert.assertNotNull(config);
    }
}
