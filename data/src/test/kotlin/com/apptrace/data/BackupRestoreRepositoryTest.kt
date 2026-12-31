package com.apptrace.data

import com.apptrace.data.repository.InMemoryLocalDbRepository
import com.apptrace.data.repository.InMemoryMockRuleRepository
import com.apptrace.data.repository.InMemoryNetworkLogRepository
import com.apptrace.data.repository.InMemoryTraceEventRepository
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupRestoreRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun restoreFromBackupMergesAndPersistsNetworkLogsWithBodies() = runTest {
        val dir = tempFolder.newFolder("net_backup")
        val file = File(dir, "network_logs.json")
        val repo = InMemoryNetworkLogRepository(maxLogs = 10)
        repo.attachPersistence(file = file)

        val restored = NetworkLog(
            id = "restored-1",
            method = "POST",
            url = "https://api.example.com/items",
            statusCode = 201,
            durationMs = 42L,
            requestTimeMillis = 1_700_000_000_000L,
            requestBody = """{"name":"widget"}""",
            responseBody = """{"id":1}""",
        )
        repo.restoreFromBackup(logs = listOf(restored))
        repo.detachPersistence()

        assertEquals(1, repo.logs.value.size)
        val reloaded = InMemoryNetworkLogRepository(maxLogs = 10)
        reloaded.attachPersistence(file = file)
        val hydrated = reloaded.loadBodies(log = restored.copy(requestBody = null, responseBody = null))
        assertEquals("""{"name":"widget"}""", hydrated.requestBody)
        assertEquals("""{"id":1}""", hydrated.responseBody)
        reloaded.detachPersistence()
    }

    @Test
    fun restoreFromBackupMergesEventsDbTablesAndMockRules() {
        val eventsRepo = InMemoryTraceEventRepository(maxEvents = 10)
        val existingEvent = TraceEvent(
            id = "ev-existing",
            type = TraceEventType.EVENT,
            title = "existing",
            subtitle = "",
            meta = "App",
            timestampMillis = 2_000L,
        )
        val restoredEvent = existingEvent.copy(id = "ev-restored", title = "restored", timestampMillis = 1_000L)
        eventsRepo.add(existingEvent)
        eventsRepo.restoreFromBackup(events = listOf(restoredEvent, existingEvent))
        assertEquals(listOf("ev-existing", "ev-restored"), eventsRepo.events.value.map { it.id })

        val dbRepo = InMemoryLocalDbRepository()
        dbRepo.upsertTable(
            DbTable(
                name = "prefs",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("k"),
                rows = emptyList(),
                updatedAtMillis = 1_000L,
            ),
        )
        dbRepo.restoreFromBackup(
            tables = listOf(
                DbTable(
                    name = "prefs",
                    type = DbStoreType.SHARED_PREFS,
                    columns = listOf("k"),
                    rows = listOf(mapOf("k" to "v")),
                    updatedAtMillis = 2_000L,
                ),
                DbTable(
                    name = "users",
                    type = DbStoreType.SQLITE,
                    columns = listOf("id"),
                    rows = listOf(mapOf("id" to "1")),
                    updatedAtMillis = 2_000L,
                ),
            ),
        )
        assertEquals(listOf("prefs", "users"), dbRepo.tables.value.map { it.name })

        val mockRepo = InMemoryMockRuleRepository()
        val rule1 = MockRule(id = "m1", method = "GET", pathPattern = "/a", statusCode = 200, responseBody = "{}")
        val rule2 = MockRule(id = "m2", method = "POST", pathPattern = "/b", statusCode = 201, responseBody = "{}")
        mockRepo.add(rule1)
        mockRepo.restoreFromBackup(rules = listOf(rule1, rule2))
        assertEquals(2, mockRepo.rules.value.size)
    }
}
