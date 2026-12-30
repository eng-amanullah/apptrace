package com.apptrace.feature.curl.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.apptrace.core.common.constants.AppTraceConstants

internal data class StoredCurlRequest(
    val id: Long,
    val command: String,
    val state: String,
    val updatedAtMillis: Long,
)

internal const val CURL_STATE_EXECUTED = "executed"

/**
 * Normalizes line endings and trims surrounding whitespace so identical cURL commands
 * compare equal without altering quoted body or header contents.
 */
internal fun normalizeCurlCommand(command: String): String =
    command.replace(oldValue = "\r\n", newValue = "\n").trim()

/**
 * Preserves the executed state once a saved cURL command has been run.
 */
internal fun resolveCurlSaveState(existingState: String, requestedState: String): String =
    if (existingState == CURL_STATE_EXECUTED || requestedState == CURL_STATE_EXECUTED) {
        CURL_STATE_EXECUTED
    } else {
        requestedState
    }

/**
 * Keeps only the most recent entry per normalized cURL command.
 * Expects [requests] ordered from newest to oldest.
 */
internal fun deduplicateCurlRequests(requests: List<StoredCurlRequest>): List<StoredCurlRequest> =
    requests.distinctBy { normalizeCurlCommand(command = it.command) }

/**
 * Finds an existing saved request matching [command] after normalization.
 */
internal fun findSavedCurlRequest(
    requests: List<StoredCurlRequest>,
    command: String,
): StoredCurlRequest? {
    val normalized = normalizeCurlCommand(command = command)
    if (normalized.isEmpty()) return null
    return requests.firstOrNull { normalizeCurlCommand(command = it.command) == normalized }
}

/**
 * Returns all request IDs whose normalized command matches [command].
 */
internal fun findMatchingCurlIds(
    requests: List<StoredCurlRequest>,
    command: String,
): List<Long> {
    val normalized = normalizeCurlCommand(command = command)
    if (normalized.isEmpty()) return emptyList()
    return requests
        .filter { normalizeCurlCommand(command = it.command) == normalized }
        .map { it.id }
}

internal class CurlRequestStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_COMMAND TEXT NOT NULL,
                $COLUMN_STATE TEXT NOT NULL,
                $COLUMN_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep saved cURL requests when future schema versions are added.
    }

    fun save(command: String, state: String): Long {
        val normalized = normalizeCurlCommand(command = command)
        val now = System.currentTimeMillis()
        val matches = queryAllRows().filter {
            normalizeCurlCommand(command = it.command) == normalized
        }
        val existing = matches.firstOrNull()
        if (existing != null) {
            val resolvedState = resolveCurlSaveState(
                existingState = existing.state,
                requestedState = state,
            )
            writableDatabase.update(
                TABLE_NAME,
                ContentValues().apply {
                    put(COLUMN_COMMAND, normalized)
                    put(COLUMN_STATE, resolvedState)
                    put(COLUMN_UPDATED_AT, now)
                },
                "$COLUMN_ID = ?",
                arrayOf(existing.id.toString()),
            )
            matches.drop(n = 1).forEach { duplicate -> delete(id = duplicate.id) }
            return existing.id
        }
        val values = ContentValues().apply {
            put(COLUMN_COMMAND, normalized)
            put(COLUMN_STATE, state)
            put(COLUMN_UPDATED_AT, now)
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    fun update(id: Long, command: String) {
        val normalized = normalizeCurlCommand(command = command)
        writableDatabase.update(
            TABLE_NAME,
            ContentValues().apply {
                put(COLUMN_COMMAND, normalized)
                put(COLUMN_UPDATED_AT, System.currentTimeMillis())
            },
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        )
        queryAllRows()
            .filter { row ->
                row.id != id && normalizeCurlCommand(command = row.command) == normalized
            }
            .forEach { duplicate -> delete(id = duplicate.id) }
    }

    fun markExecuted(id: Long) {
        writableDatabase.update(
            TABLE_NAME,
            ContentValues().apply {
                put(COLUMN_STATE, CURL_STATE_EXECUTED)
                put(COLUMN_UPDATED_AT, System.currentTimeMillis())
            },
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        )
    }

    fun list(): List<StoredCurlRequest> = deduplicateCurlRequests(requests = queryAllRows())

    private fun queryAllRows(): List<StoredCurlRequest> =
        readableDatabase.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID, COLUMN_COMMAND, COLUMN_STATE, COLUMN_UPDATED_AT),
            null,
            null,
            null,
            null,
            "$COLUMN_UPDATED_AT DESC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        StoredCurlRequest(
                            id = cursor.getLong(0),
                            command = cursor.getString(1),
                            state = cursor.getString(2),
                            updatedAtMillis = cursor.getLong(3),
                        ),
                    )
                }
            }
        }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    /**
     * Deletes every stored entry matching the normalized [command].
     */
    fun deleteByCommand(command: String) {
        findMatchingCurlIds(requests = queryAllRows(), command = command)
            .forEach { id -> delete(id = id) }
    }

    private companion object {
        const val DATABASE_NAME = AppTraceConstants.CURL_DATABASE_NAME
        const val DATABASE_VERSION = 1
        const val TABLE_NAME = "curl_requests"
        const val COLUMN_ID = "id"
        const val COLUMN_COMMAND = "command"
        const val COLUMN_STATE = "state"
        const val COLUMN_UPDATED_AT = "updated_at"
    }
}
