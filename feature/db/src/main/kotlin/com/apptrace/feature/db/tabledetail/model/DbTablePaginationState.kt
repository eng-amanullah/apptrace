package com.apptrace.feature.db.tabledetail.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage

/**
 * Pure immutable pagination state for a DB table or preference store detail view,
 * tracking loaded rows, total known count, storage offset, and fallback visibility count.
 */
data class DbTablePaginationState(
    val rows: List<Map<String, String?>>,
    val totalRowCount: Int,
    val nextStorageOffset: Int,
    val visibleCount: Int,
    val hasMoreFromStorage: Boolean,
    val storagePaginationAvailable: Boolean,
    val isLoadingNextPage: Boolean = false,
) {
    /** True when the UI should fetch the next page from storage instead of only revealing loaded rows. */
    val shouldFetchFromStorage: Boolean
        get() = visibleCount >= rows.size && storagePaginationAvailable && hasMoreFromStorage

    /** Computes whether more rows/keys can be revealed or fetched for the current view. */
    fun hasMore(filteredCount: Int, shownCount: Int): Boolean =
        shownCount < filteredCount || (storagePaginationAvailable && hasMoreFromStorage)

    /** Reveals the next in-memory slice without hitting storage. */
    fun revealNextInMemory(pageSize: Int = AppTraceConstants.DB_TABLE_PAGE_SIZE): DbTablePaginationState =
        copy(visibleCount = visibleCount + pageSize)

    /** Marks a storage page fetch as started or finished. */
    fun setLoading(loading: Boolean): DbTablePaginationState =
        copy(isLoadingNextPage = loading)

    /** Applies a fetched [page] from storage, or falls back to in-memory pagination when `null`. */
    fun applyStoragePage(
        page: DbTablePage?,
        pageSize: Int = AppTraceConstants.DB_TABLE_PAGE_SIZE,
    ): DbTablePaginationState {
        if (page == null) {
            return copy(
                storagePaginationAvailable = false,
                hasMoreFromStorage = false,
                isLoadingNextPage = false,
                visibleCount = visibleCount + pageSize,
            )
        }
        val mergedRows = rows + page.rows
        return copy(
            rows = mergedRows,
            totalRowCount = maxOf(page.totalRowCount, mergedRows.size),
            nextStorageOffset = nextStorageOffset + page.rows.size,
            visibleCount = maxOf(visibleCount + page.rows.size, mergedRows.size),
            hasMoreFromStorage = page.hasMore && page.rows.isNotEmpty(),
            isLoadingNextPage = false,
        )
    }

    /** Prepends a newly added row locally and keeps total count aligned. */
    fun prependRow(row: Map<String, String?>): DbTablePaginationState {
        val updatedRows = listOf(row) + rows
        return copy(
            rows = updatedRows,
            totalRowCount = totalRowCount + 1,
            visibleCount = visibleCount + 1,
        )
    }

    /** Replaces the row at [index] if it is within loaded bounds. */
    fun updateRow(index: Int, updated: Map<String, String?>): DbTablePaginationState {
        if (index !in rows.indices) return this
        val updatedRows = rows.toMutableList().apply { set(index = index, element = updated) }
        return copy(rows = updatedRows)
    }

    /** Deletes the row at [index] locally without shifting the underlying storage offset. */
    fun removeRow(index: Int): DbTablePaginationState {
        if (index !in rows.indices) return this
        val updatedRows = rows.toMutableList().apply { removeAt(index = index) }
        return copy(
            rows = updatedRows,
            totalRowCount = (totalRowCount - 1).coerceAtLeast(minimumValue = updatedRows.size),
        )
    }

    companion object {
        /** Builds the initial pagination state for a [table]. */
        fun fromTable(
            table: DbTable,
            storagePaginationAvailable: Boolean,
            pageSize: Int = AppTraceConstants.DB_TABLE_PAGE_SIZE,
        ): DbTablePaginationState {
            val declaredTotal = table.totalRowCount
            val knownTotal = declaredTotal ?: table.rows.size
            val hasMore = storagePaginationAvailable &&
                declaredTotal != null &&
                table.rows.size < declaredTotal
            return DbTablePaginationState(
                rows = table.rows,
                totalRowCount = knownTotal,
                nextStorageOffset = table.rows.size,
                visibleCount = pageSize,
                hasMoreFromStorage = hasMore,
                storagePaginationAvailable = storagePaginationAvailable,
            )
        }
    }
}
