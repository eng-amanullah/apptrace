package com.apptrace.data

import com.apptrace.data.repository.InMemoryLocalDbRepository
import com.apptrace.data.scanner.AndroidLocalDbScanner
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.repository.LocalDbScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidLocalDbScannerPaginationTest {

    @Test
    fun paginateMapEntriesSortsAndSlicesAcrossPages() {
        val entries = (1..45).associate { idx ->
            "key_${idx.toString().padStart(2, '0')}" to if (idx == 2) null else "val_$idx"
        }

        val page1 = AndroidLocalDbScanner.paginateMapEntries(entries = entries, offset = 0, limit = 20)
        assertEquals(20, page1.rows.size)
        assertEquals(45, page1.totalRowCount)
        assertTrue(page1.hasMore)
        assertEquals(listOf("key", "value"), page1.columns)
        assertEquals("key_01", page1.rows.first()["key"])
        assertNull(page1.rows[1]["value"])
        assertEquals("key_20", page1.rows.last()["key"])

        val page2 = AndroidLocalDbScanner.paginateMapEntries(entries = entries, offset = 20, limit = 20)
        assertEquals(20, page2.rows.size)
        assertEquals(45, page2.totalRowCount)
        assertTrue(page2.hasMore)
        assertEquals("key_21", page2.rows.first()["key"])
        assertEquals("key_40", page2.rows.last()["key"])

        val page3 = AndroidLocalDbScanner.paginateMapEntries(entries = entries, offset = 40, limit = 20)
        assertEquals(5, page3.rows.size)
        assertEquals(45, page3.totalRowCount)
        assertFalse(page3.hasMore)
        assertEquals("key_41", page3.rows.first()["key"])
        assertEquals("key_45", page3.rows.last()["key"])
    }

    @Test
    fun paginateMapEntriesHandlesEdgeOffsetsAndLimits() {
        val entries = mapOf("b" to 2, "a" to 1, "c" to 3)

        val negativeOffset = AndroidLocalDbScanner.paginateMapEntries(entries = entries, offset = -10, limit = 0)
        assertEquals(1, negativeOffset.rows.size)
        assertEquals("a", negativeOffset.rows.first()["key"])
        assertTrue(negativeOffset.hasMore)

        val pastEnd = AndroidLocalDbScanner.paginateMapEntries(entries = entries, offset = 10, limit = 20)
        assertTrue(pastEnd.rows.isEmpty())
        assertEquals(3, pastEnd.totalRowCount)
        assertFalse(pastEnd.hasMore)
    }

    @Test
    fun defaultReadPageReturnsNullForNonStorageBackedScanner() {
        val scanner = object : LocalDbScanner {
            override fun scanAll(): List<DbTable> = emptyList()
        }

        assertNull(
            scanner.readPage(
                tableName = "manual_table",
                type = DbStoreType.ROOM,
                offset = 0,
                limit = 20,
            ),
        )
    }

    @Test
    fun effectiveRowCountAndClearTableRowsStayInSync() {
        val table = DbTable(
            name = "app.orders",
            type = DbStoreType.ROOM,
            columns = listOf("id"),
            rows = listOf(mapOf("id" to "1"), mapOf("id" to "2")),
            updatedAtMillis = 1L,
            totalRowCount = 250,
        )
        assertEquals(2, table.rowCount)
        assertEquals(250, table.effectiveRowCount)

        val fallback = DbTable(
            name = "manual",
            type = DbStoreType.SQLITE,
            columns = listOf("id"),
            rows = listOf(mapOf("id" to "1")),
            updatedAtMillis = 1L,
        )
        assertEquals(1, fallback.effectiveRowCount)

        val repo = InMemoryLocalDbRepository()
        repo.upsertTable(table)
        repo.clearTableRows("app.orders")
        val cleared = repo.tables.value.first()
        assertEquals(0, cleared.rowCount)
        assertEquals(0, cleared.effectiveRowCount)
        assertEquals(0, cleared.totalRowCount)
    }
}
