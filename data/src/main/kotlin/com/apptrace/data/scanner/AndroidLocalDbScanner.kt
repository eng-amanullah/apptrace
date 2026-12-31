package com.apptrace.data.scanner

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.DbTablePage
import com.apptrace.domain.repository.LocalDbScanner
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Automatically discovers and snapshots readable local **SQLite / Room** databases
 * and **SharedPreferences** XML files in **READ-ONLY** mode without modifying host DBs.
 *
 * Initial scans load the first page together with the exact total row/key count, and
 * [readPage] fetches subsequent pages on demand using real `LIMIT`/`OFFSET` queries
 * for SQLite/Room and sorted key slices for SharedPreferences.
 *
 * Encrypted (e.g., SQLCipher) or unreadable stores are skipped safely.
 */
class AndroidLocalDbScanner(
    context: Context,
    private val maxRowsPerTable: Int = DEFAULT_MAX_ROWS_PER_TABLE,
    private val excludedPrefNames: Set<String> = DEFAULT_EXCLUDED_PREFS,
    private val excludedTableNames: Set<String> = emptySet(),
) : LocalDbScanner {
    private val appContext = context.applicationContext
    private val sqliteTableRefs = ConcurrentHashMap<String, SqliteTableRef>()
    private val initialPageSize: Int
        get() = maxRowsPerTable.coerceIn(
            minimumValue = 1,
            maximumValue = AppTraceConstants.DB_TABLE_PAGE_SIZE,
        )

    override fun scanAll(): List<DbTable> {
        val now = System.currentTimeMillis()
        val sqliteTables = scanSqliteDatabases(now)
        val prefTables = scanSharedPreferences(now)
        return sqliteTables + prefTables
    }

    override fun readPage(
        tableName: String,
        type: DbStoreType,
        offset: Int,
        limit: Int,
    ): DbTablePage? {
        return when (type) {
            DbStoreType.SHARED_PREFS -> readSharedPreferencesPage(
                displayName = tableName,
                offset = offset,
                limit = limit,
            )

            DbStoreType.SQLITE, DbStoreType.ROOM -> readSqlitePage(
                displayName = tableName,
                offset = offset,
                limit = limit,
            )

            else -> null
        }
    }

    private fun scanSqliteDatabases(timestampMillis: Long): List<DbTable> {
        val result = mutableListOf<DbTable>()
        val dbNames = runCatching { appContext.databaseList() }.getOrNull() ?: return emptyList()
        val discoveredRefs = HashMap<String, SqliteTableRef>()

        for (dbName in dbNames.sorted()) {
            if (isSqliteSidecar(dbName) || isAppTraceInternalDb(dbName)) continue
            val dbFile = appContext.getDatabasePath(dbName)
            if (!dbFile.exists() || !dbFile.canRead()) continue

            runCatching {
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
                ).use { db ->
                    val allTables = queryTableNames(db)
                    val isRoom = allTables.contains(ROOM_MASTER_TABLE)
                    val storeType = if (isRoom) DbStoreType.ROOM else DbStoreType.SQLITE
                    val shortDbName = dbName.removeSuffix(".db")

                    for (tableName in allTables) {
                        if (tableName in IGNORED_TABLES || tableName.startsWith("sqlite_")) continue
                        val displayName = "$shortDbName.$tableName"
                        if (tableName in excludedTableNames || displayName in excludedTableNames) continue

                        discoveredRefs[displayName] = SqliteTableRef(
                            dbName = dbName,
                            tableName = tableName,
                        )
                        val table = readSqliteTable(
                            db = db,
                            displayName = displayName,
                            tableName = tableName,
                            storeType = storeType,
                            timestampMillis = timestampMillis,
                        )
                        if (table != null) result.add(table)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Skipping unreadable database '$dbName': ${err.message}")
            }
        }
        sqliteTableRefs.clear()
        sqliteTableRefs.putAll(discoveredRefs)
        return result
    }

    private fun readSqlitePage(
        displayName: String,
        offset: Int,
        limit: Int,
    ): DbTablePage? {
        val ref = resolveSqliteTableRef(displayName) ?: return null
        val dbFile = appContext.getDatabasePath(ref.dbName)
        if (!dbFile.exists() || !dbFile.canRead()) return null

        return runCatching {
            SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            ).use { db ->
                val escapedTable = ref.tableName.replace("`", "``")
                val totalCount = queryRowCount(db = db, escapedTable = escapedTable)
                val safeOffset = offset.coerceAtLeast(minimumValue = 0)
                val safeLimit = limit.coerceAtLeast(minimumValue = 1)
                val (columns, rows) = readSqliteRows(
                    db = db,
                    escapedTable = escapedTable,
                    offset = safeOffset,
                    limit = safeLimit,
                )
                DbTablePage(
                    rows = rows,
                    totalRowCount = totalCount,
                    hasMore = safeOffset + rows.size < totalCount,
                    columns = columns,
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Skipping paged read for table '$displayName': ${err.message}")
        }.getOrNull()
    }

    private fun resolveSqliteTableRef(displayName: String): SqliteTableRef? {
        sqliteTableRefs[displayName]?.let { return it }
        val dbNames = runCatching { appContext.databaseList() }.getOrNull() ?: return null
        for (dbName in dbNames.sortedByDescending { it.length }) {
            if (isSqliteSidecar(dbName) || isAppTraceInternalDb(dbName)) continue
            val shortDbName = dbName.removeSuffix(".db")
            val prefix = "$shortDbName."
            if (displayName.startsWith(prefix)) {
                val tableName = displayName.removePrefix(prefix)
                if (tableName.isNotEmpty()) {
                    val ref = SqliteTableRef(dbName = dbName, tableName = tableName)
                    sqliteTableRefs[displayName] = ref
                    return ref
                }
            }
        }
        return null
    }

    private fun queryTableNames(db: SQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0))
            }
        }
        return names
    }

    private fun queryRowCount(db: SQLiteDatabase, escapedTable: String): Int {
        return db.rawQuery("SELECT COUNT(*) FROM `$escapedTable`", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun readSqliteTable(
        db: SQLiteDatabase,
        displayName: String,
        tableName: String,
        storeType: DbStoreType,
        timestampMillis: Long,
    ): DbTable? {
        return runCatching {
            val escapedTable = tableName.replace("`", "``")
            val totalCount = queryRowCount(db = db, escapedTable = escapedTable)
            val (columns, rows) = readSqliteRows(
                db = db,
                escapedTable = escapedTable,
                offset = 0,
                limit = initialPageSize,
            )
            DbTable(
                name = displayName,
                type = storeType,
                columns = columns,
                rows = rows,
                updatedAtMillis = timestampMillis,
                sensitive = isSensitiveName(displayName) || columns.any { isSensitiveName(it) },
                totalRowCount = totalCount,
            )
        }.onFailure { err ->
            Log.w(TAG, "Skipping unreadable table '$displayName': ${err.message}")
        }.getOrNull()
    }

    private fun readSqliteRows(
        db: SQLiteDatabase,
        escapedTable: String,
        offset: Int,
        limit: Int,
    ): Pair<List<String>, List<Map<String, String?>>> {
        val safeOffset = offset.coerceAtLeast(minimumValue = 0)
        val safeLimit = limit.coerceAtLeast(minimumValue = 1)
        return db.rawQuery(
            "SELECT * FROM `$escapedTable` LIMIT $safeLimit OFFSET $safeOffset",
            null,
        ).use { cursor ->
            val columns = cursor.columnNames.toList()
            val rows = ArrayList<Map<String, String?>>(cursor.count.coerceAtMost(safeLimit))
            while (cursor.moveToNext()) {
                val row = LinkedHashMap<String, String?>(columns.size)
                for (i in columns.indices) {
                    row[columns[i]] = readCursorValue(cursor, i)
                }
                rows.add(row)
            }
            columns to rows
        }
    }

    private fun readCursorValue(cursor: Cursor, index: Int): String? {
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index).toString()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toString()
            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
            Cursor.FIELD_TYPE_BLOB -> "<blob ${cursor.getBlob(index).size} bytes>"
            else -> cursor.getString(index)
        }
    }

    private fun scanSharedPreferences(timestampMillis: Long): List<DbTable> {
        val result = mutableListOf<DbTable>()
        val prefsDir = File(appContext.applicationInfo.dataDir, "shared_prefs")
        val xmlFiles = prefsDir.listFiles { file -> file.isFile && file.extension == "xml" }
            ?.sortedBy { it.name }
            ?: return emptyList()

        for (file in xmlFiles) {
            val prefName = file.nameWithoutExtension
            if (prefName in excludedPrefNames || "$PREFS_PREFIX$prefName" in excludedTableNames) continue

            runCatching {
                val entries = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE).all
                if (entries.isEmpty()) return@runCatching
                val page = paginateMapEntries(
                    entries = entries,
                    offset = 0,
                    limit = initialPageSize,
                )
                result.add(
                    DbTable(
                        name = "$PREFS_PREFIX$prefName",
                        type = DbStoreType.SHARED_PREFS,
                        columns = page.columns,
                        rows = page.rows,
                        updatedAtMillis = timestampMillis,
                        sensitive = isSensitiveName(prefName) || entries.keys.any { isSensitiveName(it) },
                        totalRowCount = page.totalRowCount,
                    ),
                )
            }.onFailure { err ->
                Log.w(TAG, "Skipping unreadable SharedPreferences '$prefName': ${err.message}")
            }
        }
        return result
    }

    private fun readSharedPreferencesPage(
        displayName: String,
        offset: Int,
        limit: Int,
    ): DbTablePage? {
        if (!displayName.startsWith(PREFS_PREFIX)) return null
        val prefName = displayName.removePrefix(PREFS_PREFIX)
        if (prefName.isEmpty() || prefName in excludedPrefNames) return null
        val prefFile = File(appContext.applicationInfo.dataDir, "shared_prefs/$prefName.xml")
        if (!prefFile.exists() || !prefFile.canRead()) return null

        return runCatching {
            val entries = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE).all
            paginateMapEntries(
                entries = entries,
                offset = offset,
                limit = limit,
            )
        }.onFailure { err ->
            Log.w(TAG, "Skipping paged read for SharedPreferences '$prefName': ${err.message}")
        }.getOrNull()
    }

    private fun isSqliteSidecar(name: String): Boolean =
        name.endsWith("-wal") || name.endsWith("-shm") || name.endsWith("-journal")

    private fun isAppTraceInternalDb(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.contains("curl") || lower.startsWith("apptrace_") || lower.contains("apptrace_curl")
    }

    private fun isSensitiveName(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.contains("secure") ||
            lower.contains("secret") ||
            lower.contains("token") ||
            lower.contains("auth") ||
            lower.contains("encrypted") ||
            lower.contains("key") ||
            lower.contains("password") ||
            lower.contains("passwd") ||
            lower.contains("cred") ||
            lower.contains("ssn") ||
            lower.contains("card") ||
            lower.contains("cvv") ||
            lower.contains("pin")
    }

    private data class SqliteTableRef(
        val dbName: String,
        val tableName: String,
    )

    companion object {
        private const val TAG = "AppTraceDbScanner"
        private const val ROOM_MASTER_TABLE = "room_master_table"
        private const val PREFS_PREFIX = "prefs."
        const val DEFAULT_MAX_ROWS_PER_TABLE = 100
        val DEFAULT_EXCLUDED_PREFS = setOf("apptrace_settings", "apptrace_seen_items", "apptrace_curls", "apptrace_curl_history")
        private val IGNORED_TABLES = setOf(
            "android_metadata",
            "sqlite_sequence",
            "sqlite_stat1",
            ROOM_MASTER_TABLE,
        )

        /** Sorts key-value entries alphabetically and returns the requested page slice. */
        internal fun paginateMapEntries(
            entries: Map<String, Any?>,
            offset: Int,
            limit: Int,
        ): DbTablePage {
            val safeOffset = offset.coerceAtLeast(minimumValue = 0)
            val safeLimit = limit.coerceAtLeast(minimumValue = 1)
            val sorted = entries.entries.sortedBy { it.key }
            val pageRows = sorted
                .asSequence()
                .drop(n = safeOffset)
                .take(n = safeLimit)
                .map { (k, v) ->
                    mapOf(
                        "key" to k,
                        "value" to v?.toString(),
                    )
                }
                .toList()
            return DbTablePage(
                rows = pageRows,
                totalRowCount = sorted.size,
                hasMore = safeOffset + pageRows.size < sorted.size,
                columns = listOf("key", "value"),
            )
        }
    }
}
