package com.apptrace.feature.db.tabledetail

import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage
import com.apptrace.feature.db.tabledetail.model.DbTablePaginationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DbTablePaginationStateTest {

    private fun rowsRange(range: IntRange): List<Map<String, String?>> =
        range.map { idx -> mapOf("id" to idx.toString(), "key" to "k_$idx", "value" to "v_$idx") }

    @Test
    fun storageBackedTableFetchesSubsequentPagesUntilComplete() {
        val initialTable = DbTable(
            name = "app.events",
            type = DbStoreType.ROOM,
            columns = listOf("id", "key", "value"),
            rows = rowsRange(1..20),
            updatedAtMillis = 1L,
            totalRowCount = 45,
        )

        var state = DbTablePaginationState.fromTable(
            table = initialTable,
            storagePaginationAvailable = true,
            pageSize = 20,
        )
        assertTrue(state.hasMoreFromStorage)
        assertTrue(state.shouldFetchFromStorage)
        assertTrue(state.hasMore(filteredCount = 20, shownCount = 20))
        assertEquals(45, state.totalRowCount)
        assertEquals(20, state.nextStorageOffset)

        state = state.setLoading(loading = true)
        assertTrue(state.isLoadingNextPage)

        state = state.applyStoragePage(
            page = DbTablePage(
                rows = rowsRange(21..40),
                totalRowCount = 45,
                hasMore = true,
            ),
            pageSize = 20,
        )
        assertFalse(state.isLoadingNextPage)
        assertEquals(40, state.rows.size)
        assertEquals(40, state.nextStorageOffset)
        assertTrue(state.hasMoreFromStorage)
        assertTrue(state.shouldFetchFromStorage)

        state = state.applyStoragePage(
            page = DbTablePage(
                rows = rowsRange(41..45),
                totalRowCount = 45,
                hasMore = false,
            ),
            pageSize = 20,
        )
        assertEquals(45, state.rows.size)
        assertEquals(45, state.nextStorageOffset)
        assertFalse(state.hasMoreFromStorage)
        assertFalse(state.hasMore(filteredCount = 45, shownCount = 45))
    }

    @Test
    fun nullPageFallsBackToInMemoryPagination() {
        val manualTable = DbTable(
            name = "manual_prefs",
            type = DbStoreType.SHARED_PREFS,
            columns = listOf("key", "value"),
            rows = rowsRange(1..30),
            updatedAtMillis = 1L,
            totalRowCount = 50,
        )

        var state = DbTablePaginationState.fromTable(
            table = manualTable,
            storagePaginationAvailable = true,
            pageSize = 20,
        )
        state = state.applyStoragePage(page = null, pageSize = 20)

        assertFalse(state.storagePaginationAvailable)
        assertFalse(state.hasMoreFromStorage)
        assertFalse(state.shouldFetchFromStorage)
        assertFalse(state.isLoadingNextPage)
        assertEquals(40, state.visibleCount)
    }

    @Test
    fun emptyPageWithHasMoreTrueStopsLooping() {
        val table = DbTable(
            name = "app.shrunk",
            type = DbStoreType.SQLITE,
            columns = listOf("id"),
            rows = rowsRange(1..20),
            updatedAtMillis = 1L,
            totalRowCount = 40,
        )

        val state = DbTablePaginationState.fromTable(
            table = table,
            storagePaginationAvailable = true,
            pageSize = 20,
        ).applyStoragePage(
            page = DbTablePage(
                rows = emptyList(),
                totalRowCount = 20,
                hasMore = true,
            ),
            pageSize = 20,
        )

        assertFalse(state.hasMoreFromStorage)
        assertFalse(state.isLoadingNextPage)
        assertEquals(20, state.totalRowCount)
    }

    @Test
    fun inMemoryRevealWorksBeforeStorageFetchAndLocalMutationsAdjustCounts() {
        val table = DbTable(
            name = "prefs.user",
            type = DbStoreType.SHARED_PREFS,
            columns = listOf("key", "value"),
            rows = rowsRange(1..35),
            updatedAtMillis = 1L,
            totalRowCount = 60,
        )

        var state = DbTablePaginationState.fromTable(
            table = table,
            storagePaginationAvailable = true,
            pageSize = 20,
        )
        assertFalse(state.shouldFetchFromStorage)
        assertTrue(state.hasMore(filteredCount = 35, shownCount = 20))

        state = state.revealNextInMemory(pageSize = 20)
        assertEquals(40, state.visibleCount)
        assertTrue(state.shouldFetchFromStorage)

        state = state.prependRow(mapOf("key" to "new_k", "value" to "new_v"))
        assertEquals(36, state.rows.size)
        assertEquals(61, state.totalRowCount)
        assertEquals(35, state.nextStorageOffset)

        state = state.updateRow(index = 0, updated = mapOf("key" to "new_k", "value" to "edited"))
        assertEquals("edited", state.rows.first()["value"])

        state = state.removeRow(index = 0)
        assertEquals(35, state.rows.size)
        assertEquals(60, state.totalRowCount)
        assertEquals(35, state.nextStorageOffset)
    }
}
