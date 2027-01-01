package com.apptrace.feature.inspector.utils

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.TraceEventRepository
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.navigation.InspectorRouteRegistry
import com.apptrace.feature.inspector.plugin.InspectorInterfaceRegistry

typealias HubTabContent = @Composable (
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) -> Unit

/** Lightweight DI bridge keeping `:feature` decoupled from `:apptrace` and individual tab modules. */
object InspectorActivityHolder {
    var storeProvider: (() -> InspectorStore)? = null
    var mockRuleRepositoryProvider: (() -> MockRuleRepository)? = null
    var networkLogRepositoryProvider: (() -> NetworkLogRepository)? = null
    var traceEventRepositoryProvider: (() -> TraceEventRepository)? = null
    var domainProvider: (() -> Set<String>)? = null
    var onRefreshDb: (() -> Unit)? = null
    var networkBodyLoader: (suspend (NetworkLog) -> NetworkLog)? = null
    var redactedHeadersProvider: (() -> Set<String>)? = null
    var feedTab: HubTabContent? = null
    var mocksTab: HubTabContent? = null
    var dbTab: HubTabContent? = null
    var curlTab: HubTabContent? = null
    var settingsTab: HubTabContent? = null
    var onSaveBackupToTree: (suspend (treeUri: String) -> Result<Long>)? = null
    var onSaveBackupToDocument: (suspend (documentUri: String) -> Result<Long>)? = null
    var onRestoreBackupFromDocument: (suspend (documentUri: String) -> Result<Int>)? = null
    var onDeleteBackupFromTree: (suspend (treeUri: String) -> Result<Boolean>)? = null
    var onDeleteBackupDocument: (suspend (documentUri: String) -> Result<Boolean>)? = null
    var onDisableExternalBackup: (() -> Unit)? = null
    var onBackupTreeSelected: ((treeUri: String) -> Unit)? = null
    var onBackupDocumentCreated: ((documentUri: String) -> Unit)? = null
    var onBackupDocumentOpened: ((documentUri: String) -> Unit)? = null
    var backupFileNameProvider: (() -> String)? = null
    var hasBackupTreePermissionProvider: ((treeUri: String) -> Boolean)? = null
    val routes = InspectorRouteRegistry()
    val interfaces = InspectorInterfaceRegistry()
}
