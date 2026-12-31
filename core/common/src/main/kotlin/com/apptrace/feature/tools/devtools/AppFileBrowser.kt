package com.apptrace.feature.tools.devtools

import java.io.File

data class AppFileEntry(
    val name: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val childCount: Int = 0,
) {
    /** True when this entry is a directory containing at least one child item. */
    val hasChildren: Boolean
        get() = isDirectory && childCount > 0
}

data class DirectoryClearResult(
    val deletedCount: Int,
    val failedCount: Int,
)

/**
 * Safe helper for browsing, previewing, and deleting files inside the host app's
 * private `cacheDir` and `filesDir`.
 */
object AppFileBrowser {
    fun listEntries(dir: File): List<AppFileEntry> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles().orEmpty()
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(java.util.Locale.US) })
            .map { file ->
                val isDir = file.isDirectory
                val children = if (isDir) {
                    runCatching { file.list()?.size ?: 0 }.getOrDefault(0)
                } else {
                    0
                }
                AppFileEntry(
                    name = file.name,
                    absolutePath = file.absolutePath,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else file.length(),
                    lastModifiedMillis = file.lastModified(),
                    childCount = children,
                )
            }
    }

    /** Returns true when [dir] exists, is a directory, and contains at least one entry. */
    fun hasEntries(dir: File?): Boolean {
        if (dir == null || !dir.exists() || !dir.isDirectory) return false
        return runCatching { dir.list()?.isNotEmpty() == true }.getOrDefault(false)
    }

    fun clearDirectoryContents(dir: File): DirectoryClearResult {
        if (!dir.exists() || !dir.isDirectory) return DirectoryClearResult(deletedCount = 0, failedCount = 0)
        val files = runCatching { dir.listFiles() }
            .getOrElse { return DirectoryClearResult(deletedCount = 0, failedCount = 1) }
            ?: return DirectoryClearResult(deletedCount = 0, failedCount = 0)
        var deletedCount = 0
        var failedCount = 0
        files.forEach { file ->
            val entryCount = runCatching { file.walkTopDown().count() }.getOrDefault(1)
            if (runCatching { file.deleteRecursively() }.getOrDefault(false)) {
                deletedCount += entryCount
            } else {
                failedCount++
            }
        }
        return DirectoryClearResult(deletedCount = deletedCount, failedCount = failedCount)
    }

    fun clearCacheDirectories(directories: List<File>): DirectoryClearResult =
        directories.distinctBy { it.absolutePath }.fold(
            initial = DirectoryClearResult(deletedCount = 0, failedCount = 0),
        ) { total, directory ->
            val cleared = clearDirectoryContents(dir = directory)
            DirectoryClearResult(
                deletedCount = total.deletedCount + cleared.deletedCount,
                failedCount = total.failedCount + cleared.failedCount,
            )
        }

    fun readPreview(file: File, maxChars: Int = 4_000): String {
        if (!file.exists() || !file.isFile) return ""
        return runCatching {
            val content = file.readText(Charsets.UTF_8)
            if (content.length > maxChars) {
                content.take(maxChars) + "\n… (truncated, ${file.length()} bytes total)"
            } else {
                content
            }
        }.getOrElse { err -> "Unable to preview: ${err.message}" }
    }

    fun deleteEntry(file: File): Boolean = runCatching {
        if (file.isDirectory) file.deleteRecursively() else file.delete()
    }.getOrDefault(false)

    fun formatSize(bytes: Long): String = when {
        bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }
}
