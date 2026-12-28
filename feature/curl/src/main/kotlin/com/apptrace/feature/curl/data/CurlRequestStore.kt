package com.apptrace.feature.curl.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal data class StoredCurlRequest(
    val id: Long,
    val command: String,
    val state: String,
    val updatedAtMillis: Long,
)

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
        val values = ContentValues().apply {
            put(COLUMN_COMMAND, command)
            put(COLUMN_STATE, state)
            put(COLUMN_UPDATED_AT, System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    fun update(id: Long, command: String) {
        writableDatabase.update(
            TABLE_NAME,
            ContentValues().apply {
                put(COLUMN_COMMAND, command)
                put(COLUMN_UPDATED_AT, System.currentTimeMillis())
            },
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        )
    }

    fun markExecuted(id: Long) {
        writableDatabase.update(
            TABLE_NAME,
            ContentValues().apply {
                put(COLUMN_STATE, STATE_EXECUTED)
                put(COLUMN_UPDATED_AT, System.currentTimeMillis())
            },
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        )
    }

    fun list(): List<StoredCurlRequest> =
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

    private companion object {
        const val DATABASE_NAME = "apptrace_curl_history.db"
        const val DATABASE_VERSION = 1
        const val TABLE_NAME = "curl_requests"
        const val COLUMN_ID = "id"
        const val COLUMN_COMMAND = "command"
        const val COLUMN_STATE = "state"
        const val COLUMN_UPDATED_AT = "updated_at"
        const val STATE_EXECUTED = "executed"
    }
}
