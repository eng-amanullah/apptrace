package com.apptrace.feature.mockstudio.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.mockstudio.contract.MockStudioEffect
import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioState
import com.apptrace.feature.mockstudio.contract.MockStudioTab
import com.apptrace.feature.mockstudio.engine.BuilderUndoRedoStack
import com.apptrace.feature.mockstudio.engine.MockSiteBuilderEngine
import com.apptrace.feature.mockstudio.engine.MockSiteProjectStore
import com.apptrace.feature.mockstudio.engine.UrlSiteImporter
import com.apptrace.feature.mockstudio.engine.ZipSiteImporter
import com.apptrace.feature.mockstudio.model.MockSiteComponentType
import com.apptrace.feature.mockstudio.model.MockSiteImportReport
import com.apptrace.feature.mockstudio.model.MockSitePage
import com.apptrace.feature.mockstudio.model.MockSiteProject
import com.apptrace.feature.mockstudio.model.MockSiteScenario
import com.apptrace.feature.mockstudio.model.MockSiteSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID

/**
 * MVI ViewModel managing Mock Website Studio projects, safe ZIP/URL imports,
 * visual builder undo/redo state, scenarios, and shared AppTrace mock rules.
 */
class MockStudioViewModel : ViewModel() {
    private var store: MockSiteProjectStore? = null
    private val urlImporter = UrlSiteImporter()
    private val mockRuleRepository = InspectorActivityHolder.mockRuleRepositoryProvider?.invoke()
    private var builderHistory: BuilderUndoRedoStack<MockSitePage>? = null

    private val _state = MutableStateFlow(value = MockStudioState())
    val state: StateFlow<MockStudioState> = _state.asStateFlow()

    private val _effects = Channel<MockStudioEffect>(capacity = Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        mockRuleRepository?.let { repo ->
            viewModelScope.launch {
                repo.rules.collect { rules ->
                    _state.update { it.copy(sharedMockRules = rules) }
                }
            }
        }
    }

    fun attachContext(context: Context) {
        if (store != null) return
        val projectStore = MockSiteProjectStore(baseDir = context.filesDir)
        store = projectStore
        val loaded = projectStore.loadAll()
        val first = loaded.firstOrNull()
        _state.update {
            it.copy(
                projects = loaded,
                selectedProjectId = first?.id,
                selectedPageId = first?.pages?.firstOrNull()?.id,
                selectedProjectDir = first?.let { p -> projectStore.projectDir(p.id) },
            )
        }
    }

    fun onEvent(event: MockStudioEvent) {
        when (event) {
            is MockStudioEvent.SelectTab -> _state.update { it.copy(selectedTab = event.tab) }
            is MockStudioEvent.SelectProject -> selectProject(event.projectId)
            is MockStudioEvent.SelectPage -> selectPage(event.pageId)
            is MockStudioEvent.UpdateSiteName -> _state.update { it.copy(siteNameInput = event.value) }
            is MockStudioEvent.UpdateImportUrl -> _state.update { it.copy(importUrlInput = event.value) }
            is MockStudioEvent.UpdateImportZipPath -> _state.update { it.copy(importZipPathInput = event.value) }
            MockStudioEvent.CreateVisualProject -> createVisualProject()
            MockStudioEvent.ImportFromZipPath -> importZipFromPath()
            MockStudioEvent.ImportFromUrl -> importFromUrl()
            is MockStudioEvent.AddComponent -> mutateCurrentPage { page ->
                MockSiteBuilderEngine.addComponent(page, MockSiteBuilderEngine.defaultComponent(event.type))
            }
            is MockStudioEvent.RemoveComponent -> mutateCurrentPage { page ->
                MockSiteBuilderEngine.removeComponent(page, event.componentId)
            }
            is MockStudioEvent.MoveComponent -> mutateCurrentPage { page ->
                MockSiteBuilderEngine.moveComponent(page, event.componentId, event.direction)
            }
            is MockStudioEvent.DuplicateComponent -> mutateCurrentPage { page ->
                MockSiteBuilderEngine.duplicateComponent(page, event.componentId)
            }
            MockStudioEvent.UndoBuilder -> applyUndoRedo(isUndo = true)
            MockStudioEvent.RedoBuilder -> applyUndoRedo(isUndo = false)
            MockStudioEvent.AddPage -> addPage()
            MockStudioEvent.AddScenario -> addScenario()
            is MockStudioEvent.ToggleScenario -> toggleScenario(event.scenarioId)
            is MockStudioEvent.ToggleSpaFallback -> updateProject { it.copy(spaFallbackEnabled = event.enabled) }
            is MockStudioEvent.ToggleOfflineMode -> updateProject { it.copy(blockExternalNetwork = event.enabled) }
            is MockStudioEvent.DuplicateProject -> {
                val updated = store?.duplicate(event.projectId) ?: return
                _state.update { it.copy(projects = updated, statusMessage = "Project duplicated") }
            }
            is MockStudioEvent.DeleteProject -> {
                val updated = store?.delete(event.projectId) ?: return
                val next = updated.firstOrNull()
                _state.update {
                    it.copy(
                        projects = updated,
                        selectedProjectId = next?.id,
                        selectedPageId = next?.pages?.firstOrNull()?.id,
                        selectedProjectDir = next?.let { p -> store?.projectDir(p.id) },
                        statusMessage = "Project deleted",
                    )
                }
            }
            MockStudioEvent.ResetStudio -> {
                val cleared = store?.resetAll().orEmpty()
                builderHistory = null
                _state.update {
                    it.copy(
                        projects = cleared,
                        selectedProjectId = null,
                        selectedPageId = null,
                        selectedProjectDir = null,
                        lastImportReport = null,
                        statusMessage = "Mock Website Studio cleared",
                    )
                }
            }
            MockStudioEvent.CopyRenderedHtml -> copyRenderedHtml()
            is MockStudioEvent.ToggleSharedMockRule -> mockRuleRepository?.toggle(event.ruleId)
        }
    }

    private fun createVisualProject() {
        val projectStore = store ?: return
        val name = _state.value.siteNameInput.trim().ifBlank { "Mock Site ${_state.value.projects.size + 1}" }
        val page = MockSitePage(
            id = "page_${UUID.randomUUID().toString().take(8)}",
            routePath = "/index.html",
            title = "Home",
            components = listOf(
                MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HEADER),
                MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HERO_SECTION),
                MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.API_BLOCK),
            ),
        )
        val project = MockSiteProject(
            id = "site_${UUID.randomUUID().toString().take(8)}",
            name = name,
            sourceType = MockSiteSourceType.VISUAL_BUILDER,
            pages = listOf(page),
            scenarios = listOf(
                MockSiteScenario("sc_ok", "Happy Path", "200 OK local responses", defaultStatusCode = 200, active = true),
            ),
        )
        val html = MockSiteBuilderEngine.renderPageHtml(project, page)
        projectStore.writeRenderedEntry(project, html)
        val updated = projectStore.upsert(project)
        builderHistory = BuilderUndoRedoStack(initial = page)
        _state.update {
            it.copy(
                projects = updated,
                selectedProjectId = project.id,
                selectedPageId = page.id,
                selectedProjectDir = projectStore.projectDir(project.id),
                selectedTab = MockStudioTab.BUILDER,
                siteNameInput = "",
                canUndo = false,
                canRedo = false,
                statusMessage = "Created $name",
            )
        }
    }

    private fun importZipFromPath() {
        val projectStore = store ?: return
        val zipPath = _state.value.importZipPathInput.trim()
        if (zipPath.isBlank()) {
            _state.update { it.copy(statusMessage = "Provide a local .zip file path") }
            return
        }
        val projectId = "site_${UUID.randomUUID().toString().take(8)}"
        val siteName = _state.value.siteNameInput.trim().ifBlank { File(zipPath).nameWithoutExtension.ifBlank { "ZIP Site" } }
        val destDir = projectStore.projectDir(projectId)
        _state.update { it.copy(isImporting = true) }

        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                val zipFile = File(zipPath)
                if (!zipFile.exists() || !zipFile.isFile) {
                    return@withContext MockSiteImportReport(
                        source = zipPath,
                        succeeded = false,
                        errorMessage = "ZIP file not found: $zipPath",
                    )
                }
                FileInputStream(zipFile).use { stream ->
                    ZipSiteImporter.importFromStream(
                        inputStream = stream,
                        destinationDir = destDir,
                        sourceLabel = zipFile.name,
                    )
                }
            }
            if (report.succeeded) {
                val project = MockSiteProject(
                    id = projectId,
                    name = siteName,
                    sourceType = MockSiteSourceType.ZIP_IMPORT,
                    entryFile = report.entryFile,
                    lastImportReport = report,
                )
                val updated = projectStore.upsert(project)
                _state.update {
                    it.copy(
                        isImporting = false,
                        projects = updated,
                        selectedProjectId = project.id,
                        selectedProjectDir = destDir,
                        lastImportReport = report,
                        statusMessage = "Imported ${report.importedFiles.size} files",
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isImporting = false,
                        lastImportReport = report,
                        statusMessage = report.errorMessage,
                    )
                }
            }
        }
    }

    private fun importFromUrl() {
        val projectStore = store ?: return
        val url = _state.value.importUrlInput.trim()
        val projectId = "site_${UUID.randomUUID().toString().take(8)}"
        val siteName = _state.value.siteNameInput.trim().ifBlank { url.removePrefix("https://").removePrefix("http://").substringBefore('/').ifBlank { "URL Snapshot" } }
        val destDir = projectStore.projectDir(projectId)
        _state.update { it.copy(isImporting = true) }

        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                urlImporter.importUrl(rawUrl = url, destinationDir = destDir)
            }
            if (report.succeeded) {
                val project = MockSiteProject(
                    id = projectId,
                    name = siteName,
                    sourceType = MockSiteSourceType.URL_IMPORT,
                    entryFile = report.entryFile,
                    sourceUrl = url,
                    lastImportReport = report,
                )
                val updated = projectStore.upsert(project)
                _state.update {
                    it.copy(
                        isImporting = false,
                        projects = updated,
                        selectedProjectId = project.id,
                        selectedProjectDir = destDir,
                        lastImportReport = report,
                        statusMessage = "Snapshot imported (${report.importedFiles.size} file(s))",
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isImporting = false,
                        lastImportReport = report,
                        statusMessage = report.errorMessage,
                    )
                }
            }
        }
    }

    private fun selectProject(projectId: String) {
        val proj = _state.value.projects.firstOrNull { it.id == projectId } ?: return
        val page = proj.pages.firstOrNull()
        builderHistory = page?.let { BuilderUndoRedoStack(it) }
        _state.update {
            it.copy(
                selectedProjectId = projectId,
                selectedPageId = page?.id,
                selectedProjectDir = store?.projectDir(projectId),
                lastImportReport = proj.lastImportReport,
                canUndo = false,
                canRedo = false,
            )
        }
    }

    private fun selectPage(pageId: String) {
        val proj = _state.value.selectedProject ?: return
        val page = proj.pages.firstOrNull { it.id == pageId } ?: return
        builderHistory = BuilderUndoRedoStack(page)
        _state.update { it.copy(selectedPageId = pageId, canUndo = false, canRedo = false) }
    }

    private fun mutateCurrentPage(transform: (MockSitePage) -> MockSitePage) {
        val currentPage = _state.value.selectedPage ?: return
        val history = builderHistory ?: BuilderUndoRedoStack(currentPage).also { builderHistory = it }
        val updatedPage = transform(currentPage)
        history.push(updatedPage)
        commitPage(updatedPage, history)
    }

    private fun applyUndoRedo(isUndo: Boolean) {
        val history = builderHistory ?: return
        val page = if (isUndo) history.undo() else history.redo()
        commitPage(page, history)
    }

    private fun commitPage(page: MockSitePage, history: BuilderUndoRedoStack<MockSitePage>) {
        val projectStore = store ?: return
        val proj = _state.value.selectedProject ?: return
        val updatedProj = proj.copy(
            pages = proj.pages.map { if (it.id == page.id) page else it },
        )
        projectStore.writeRenderedEntry(updatedProj, MockSiteBuilderEngine.renderPageHtml(updatedProj, page))
        val updatedList = projectStore.upsert(updatedProj)
        _state.update {
            it.copy(
                projects = updatedList,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
    }

    private fun addPage() {
        val proj = _state.value.selectedProject ?: return
        val idx = proj.pages.size + 1
        val newPage = MockSitePage(
            id = "page_${UUID.randomUUID().toString().take(8)}",
            routePath = "/page-$idx.html",
            title = "Page $idx",
            components = listOf(MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HEADER)),
        )
        updateProject { it.copy(pages = it.pages + newPage) }
        _state.update { it.copy(selectedPageId = newPage.id) }
    }

    private fun addScenario() {
        val proj = _state.value.selectedProject ?: return
        val idx = proj.scenarios.size + 1
        val newSc = MockSiteScenario(
            id = "sc_${UUID.randomUUID().toString().take(8)}",
            name = "Error Scenario $idx",
            description = "Simulated 503 with 400ms latency",
            defaultStatusCode = 503,
            delayMs = 400L,
            simulateOffline = true,
        )
        updateProject { it.copy(scenarios = it.scenarios + newSc) }
    }

    private fun toggleScenario(scenarioId: String) {
        updateProject { proj ->
            proj.copy(scenarios = proj.scenarios.map { it.copy(active = it.id == scenarioId) })
        }
    }

    private fun updateProject(transform: (MockSiteProject) -> MockSiteProject) {
        val projectStore = store ?: return
        val current = _state.value.selectedProject ?: return
        val updated = projectStore.upsert(transform(current))
        _state.update { it.copy(projects = updated) }
    }

    private fun copyRenderedHtml() {
        val proj = _state.value.selectedProject ?: return
        val page = _state.value.selectedPage
        val html = if (page != null) {
            MockSiteBuilderEngine.renderPageHtml(proj, page)
        } else {
            val file = store?.projectDir(proj.id)?.let { File(it, proj.entryFile) }
            file?.takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()
        }
        viewModelScope.launch {
            _effects.send(MockStudioEffect.CopyText(label = "${proj.name}.html", text = html))
        }
    }
}
