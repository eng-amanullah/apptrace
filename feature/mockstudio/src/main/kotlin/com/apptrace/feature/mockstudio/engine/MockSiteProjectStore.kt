package com.apptrace.feature.mockstudio.engine

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.feature.mockstudio.model.MockSiteProject
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Isolated per-project file storage rooted at `<filesDir>/apptrace_mock_sites/`.
 * Guarantees each mock site owns its own directory with no cross-project leakage.
 */
class MockSiteProjectStore(
    baseDir: File,
) {
    private val rootDir = File(baseDir, AppTraceConstants.MOCK_STUDIO_DIR_NAME).apply { mkdirs() }
    private val indexFile = File(rootDir, "projects.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun projectDir(projectId: String): File {
        val safeId = projectId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(rootDir, safeId).apply { mkdirs() }
    }

    fun loadAll(): List<MockSiteProject> {
        if (!indexFile.exists()) return seedStitchDemoProjects()
        return runCatching {
            val content = indexFile.readText(Charsets.UTF_8)
            if (content.isBlank()) seedStitchDemoProjects()
            else json.decodeFromString(ListSerializer(MockSiteProject.serializer()), content)
        }.getOrElse { seedStitchDemoProjects() }
    }

    private fun seedStitchDemoProjects(): List<MockSiteProject> {
        val p1 = MockSiteProject(
            id = "site_gp_checkout",
            name = "GP Pay Checkout Sandbox",
            sourceType = com.apptrace.feature.mockstudio.model.MockSiteSourceType.VISUAL_BUILDER,
            pages = listOf(
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "p1", routePath = "/", title = "Home"),
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "p2", routePath = "/checkout", title = "Checkout"),
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "p3", routePath = "/verify-otp", title = "OTP Verification"),
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "p4", routePath = "/receipt", title = "Receipt"),
            ),
        )
        val p2 = MockSiteProject(
            id = "site_kyc_flow",
            name = "KYC Document Upload Flow",
            sourceType = com.apptrace.feature.mockstudio.model.MockSiteSourceType.ZIP_IMPORT,
            entryFile = "kyc-portal-v2.zip",
            pages = listOf(
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "k1", routePath = "/", title = "Start"),
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "k2", routePath = "/upload", title = "Upload NID"),
                com.apptrace.feature.mockstudio.model.MockSitePage(id = "k3", routePath = "/status", title = "Status"),
            ),
        )
        val initial = listOf(p1, p2)
        saveAll(initial)
        return initial
    }

    @Synchronized
    fun saveAll(projects: List<MockSiteProject>) {
        runCatching {
            val tmp = File(rootDir, "projects.json.tmp")
            val encoded = json.encodeToString(ListSerializer(MockSiteProject.serializer()), projects)
            tmp.writeText(encoded, Charsets.UTF_8)
            tmp.renameTo(indexFile)
        }
    }

    fun upsert(project: MockSiteProject): List<MockSiteProject> {
        val current = loadAll().filterNot { it.id == project.id }
        val updated = listOf(project.copy(updatedAtMs = System.currentTimeMillis())) + current
        saveAll(updated)
        return updated
    }

    fun delete(projectId: String): List<MockSiteProject> {
        val updated = loadAll().filterNot { it.id == projectId }
        saveAll(updated)
        runCatching { projectDir(projectId).deleteRecursively() }
        return updated
    }

    fun duplicate(projectId: String): List<MockSiteProject> {
        val existing = loadAll()
        val original = existing.firstOrNull { it.id == projectId } ?: return existing
        val newId = "site_${UUID.randomUUID().toString().take(8)}"
        val srcDir = projectDir(original.id)
        val dstDir = projectDir(newId)
        runCatching { srcDir.copyRecursively(dstDir, overwrite = true) }
        val copy = original.copy(
            id = newId,
            name = "${original.name} (Copy)",
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis(),
        )
        val updated = listOf(copy) + existing
        saveAll(updated)
        return updated
    }

    fun writeRenderedEntry(project: MockSiteProject, html: String): File {
        val file = File(projectDir(project.id), project.entryFile)
        file.parentFile?.mkdirs()
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    fun resetAll(): List<MockSiteProject> {
        runCatching { rootDir.deleteRecursively() }
        rootDir.mkdirs()
        return emptyList()
    }
}
