package com.apptrace.domain.repository

import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage

/**
 * Abstraction for discovering and snapshotting readable local databases
 * and key-value preference stores.
 */
interface LocalDbScanner {
    fun scanAll(): List<DbTable>

    /**
     * Reads a paged slice of rows from the given storage table or preference store.
     * Returns `null` when the table is not backed by a live local store (e.g. manually registered).
     */
    fun readPage(
        tableName: String,
        type: DbStoreType,
        offset: Int,
        limit: Int,
    ): DbTablePage? = null
}
