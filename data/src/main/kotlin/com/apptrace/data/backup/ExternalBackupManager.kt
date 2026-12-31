package com.apptrace.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.apptrace.core.common.constants.AppTraceConstants
import java.io.IOException

/**
 * Storage Access Framework helper for reading and writing App Trace backup files
 * outside the host app sandbox without requiring broad storage permissions.
 */
object ExternalBackupManager {
    /** Returns `true` if the app currently holds a persisted write grant for [treeUriString]. */
    fun hasPersistedWritePermission(context: Context, treeUriString: String): Boolean {
        if (treeUriString.isBlank()) return false
        val target = Uri.parse(treeUriString)
        return runCatching {
            context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == target && perm.isWritePermission
            }
        }.getOrDefault(defaultValue = false)
    }

    /** Releases a previously persisted SAF tree permission if still held. */
    fun releaseTreePermission(context: Context, treeUriString: String) {
        if (treeUriString.isBlank()) return
        val target = Uri.parse(treeUriString)
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                target,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    /** Writes [content] to [fileName] inside the user-selected SAF directory [treeUriString]. */
    fun writeToTree(
        context: Context,
        treeUriString: String,
        fileName: String,
        content: String,
    ): Result<Unit> = runCatching {
        if (treeUriString.isBlank()) {
            throw IllegalStateException("No backup folder selected")
        }
        val resolver = context.contentResolver
        val treeUri = Uri.parse(treeUriString)
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val existingUri = findChildDocumentUri(
            context = context,
            treeUri = treeUri,
            parentDocId = treeDocId,
            displayName = fileName,
        )
        val targetUri = existingUri ?: DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            AppTraceConstants.MIME_JSON,
            fileName,
        ) ?: throw IOException("Unable to create backup file in selected folder")

        writeUtf8(context = context, uri = targetUri, content = content)
    }

    /** Writes [content] to a document URI returned by `ACTION_CREATE_DOCUMENT`. */
    fun writeToDocument(
        context: Context,
        documentUriString: String,
        content: String,
    ): Result<Unit> = runCatching {
        if (documentUriString.isBlank()) {
            throw IllegalStateException("No backup file selected")
        }
        writeUtf8(context = context, uri = Uri.parse(documentUriString), content = content)
    }

    /** Reads UTF-8 text from a document URI returned by `ACTION_OPEN_DOCUMENT`. */
    fun readFromDocument(
        context: Context,
        documentUriString: String,
    ): Result<String> = runCatching {
        if (documentUriString.isBlank()) {
            throw IllegalStateException("No backup file selected")
        }
        val uri = Uri.parse(documentUriString)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IOException("Unable to open selected backup file")
    }

    /** Deletes [fileName] inside the user-selected SAF directory [treeUriString]. */
    fun deleteFromTree(
        context: Context,
        treeUriString: String,
        fileName: String,
    ): Result<Boolean> = runCatching {
        if (treeUriString.isBlank()) {
            throw IllegalStateException("No backup folder selected")
        }
        val treeUri = Uri.parse(treeUriString)
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val existingUri = findChildDocumentUri(
            context = context,
            treeUri = treeUri,
            parentDocId = treeDocId,
            displayName = fileName,
        ) ?: return@runCatching false
        DocumentsContract.deleteDocument(context.contentResolver, existingUri)
    }

    /** Deletes a backup file URI returned by `ACTION_OPEN_DOCUMENT`. */
    fun deleteDocument(
        context: Context,
        documentUriString: String,
    ): Result<Boolean> = runCatching {
        if (documentUriString.isBlank()) {
            throw IllegalStateException("No backup file selected")
        }
        DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(documentUriString))
    }

    private fun findChildDocumentUri(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        displayName: String,
    ): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        return runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIdx) == displayName) {
                        val docId = cursor.getString(idIdx)
                        return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun writeUtf8(context: Context, uri: Uri, content: String) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri, "w")
            ?: throw IOException("Unable to open backup file for writing")
        stream.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }
}
