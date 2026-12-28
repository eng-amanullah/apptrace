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
        // Test single-argument overloads enabled by @JvmOverloads & @JvmStatic
        AppTraceConfig config = new AppTraceConfig();

        AppTrace.logEvent("java_event");
        AppTrace.logEvent("java_event", "subtitle");
        AppTrace.logEvent("java_event", "subtitle", "JavaMeta");
        AppTrace.logEvent("java_event", "subtitle", "JavaMeta", "details");

        AppTrace.logCrash(new RuntimeException("Java Exception"));
        AppTrace.logCrash(new RuntimeException("Java Exception"), "sub");
        AppTrace.logCrash(new RuntimeException("Java Exception"), "sub", "JavaCrash");

        AppTrace.logAnr("Main thread stall");
        AppTrace.logAnr("Main thread stall", 2500L);

        AppTrace.trackRecomposition("JavaScreen");
        AppTrace.trackRecomposition("JavaScreen", "Tag");

        AppTrace.watchLeak(new Object());
        AppTrace.watchLeak(new Object(), "JavaLeakTest");

        AppTrace.recordScreen("JavaScreen");
        AppTrace.recordScreen("JavaScreen", "RESUMED");
        AppTrace.recordScreen("JavaScreen", "PAUSED", 1500L);

        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");

        MockRule rule = new MockRule("r1", "GET", "/users", 200, 0L, "{}", headers, true);
        AppTrace.addMockRule(rule);
        AppTrace.toggleMockRule("r1");
        AppTrace.removeMockRule("r1");

        DbTable table = new DbTable("test_table", DbStoreType.ROOM, Collections.singletonList("id"), Collections.emptyList(), System.currentTimeMillis(), false);
        AppTrace.registerDbTable(table);
        AppTrace.refreshDbTables();
        AppTrace.clearDbTable("test_table");

        AppTrace.pruneExpiredLogs();
        AppTrace.clearAll();
        AppTrace.shutdown();
        AppTrace.shutdown(true);

        org.junit.Assert.assertNotNull(config);
    }
}
