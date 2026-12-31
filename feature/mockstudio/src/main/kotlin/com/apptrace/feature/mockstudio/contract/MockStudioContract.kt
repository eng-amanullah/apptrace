package com.apptrace.feature.mockstudio.contract

import com.apptrace.domain.model.MockRule
import com.apptrace.feature.mockstudio.model.MockSiteComponentType
import com.apptrace.feature.mockstudio.model.MockSiteImportReport
import com.apptrace.feature.mockstudio.model.MockSiteProject
import java.io.File

/** Navigation tabs inside Mock Website Studio. */
enum class MockStudioTab {
    PROJECTS,
    CREATE,
    BUILDER,
    PAGES,
    APIS,
    SCENARIOS,
    PREVIEW,
    SETTINGS,
}

/** Immutable UI state rendered by [com.apptrace.feature.mockstudio.ui.MockStudioContent]. */
data class MockStudioState(
    val selectedTab: MockStudioTab = MockStudioTab.PROJECTS,
    val projects: List<MockSiteProject> = emptyList(),
    val selectedProjectId: String? = null,
    val selectedPageId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isImporting: Boolean = false,
    val siteNameInput: String = "",
    val importUrlInput: String = "https://example.com",
    val importZipPathInput: String = "",
    val lastImportReport: MockSiteImportReport? = null,
    val sharedMockRules: List<MockRule> = emptyList(),
    val selectedProjectDir: File? = null,
    val statusMessage: String? = null,
) {
    val selectedProject: MockSiteProject?
        get() = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()

    val selectedPage
        get() = selectedProject?.pages?.firstOrNull { it.id == selectedPageId }
            ?: selectedProject?.pages?.firstOrNull()
}

/** User intents dispatched to [com.apptrace.feature.mockstudio.ui.MockStudioViewModel]. */
sealed interface MockStudioEvent {
    data class SelectTab(val tab: MockStudioTab) : MockStudioEvent
    data class SelectProject(val projectId: String) : MockStudioEvent
    data class SelectPage(val pageId: String) : MockStudioEvent
    data class UpdateSiteName(val value: String) : MockStudioEvent
    data class UpdateImportUrl(val value: String) : MockStudioEvent
    data class UpdateImportZipPath(val value: String) : MockStudioEvent
    data object CreateVisualProject : MockStudioEvent
    data object ImportFromZipPath : MockStudioEvent
    data object ImportFromUrl : MockStudioEvent
    data class AddComponent(val type: MockSiteComponentType) : MockStudioEvent
    data class RemoveComponent(val componentId: String) : MockStudioEvent
    data class MoveComponent(val componentId: String, val direction: Int) : MockStudioEvent
    data class DuplicateComponent(val componentId: String) : MockStudioEvent
    data object UndoBuilder : MockStudioEvent
    data object RedoBuilder : MockStudioEvent
    data object AddPage : MockStudioEvent
    data object AddScenario : MockStudioEvent
    data class ToggleScenario(val scenarioId: String) : MockStudioEvent
    data class ToggleSpaFallback(val enabled: Boolean) : MockStudioEvent
    data class ToggleOfflineMode(val enabled: Boolean) : MockStudioEvent
    data class DuplicateProject(val projectId: String) : MockStudioEvent
    data class DeleteProject(val projectId: String) : MockStudioEvent
    data object ResetStudio : MockStudioEvent
    data object CopyRenderedHtml : MockStudioEvent
    data class ToggleSharedMockRule(val ruleId: String) : MockStudioEvent
}

/** One-shot side effects emitted by [com.apptrace.feature.mockstudio.ui.MockStudioViewModel]. */
sealed interface MockStudioEffect {
    data class CopyText(val label: String, val text: String) : MockStudioEffect
}
