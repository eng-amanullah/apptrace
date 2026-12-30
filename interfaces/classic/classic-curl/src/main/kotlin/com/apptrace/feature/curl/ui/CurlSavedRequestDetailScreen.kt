package com.apptrace.feature.curl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.network.CurlParser
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.curl.data.CurlRequestStore
import com.apptrace.feature.curl.navigation.CurlSavedRequestRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun CurlSavedRequestDetailScreen(
    request: CurlSavedRequestRoute,
    palette: AppTracePalette,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context, request.id) { CurlRequestStore(context) }
    val scope = rememberCoroutineScope()
    var command by rememberSaveable(request.id) { mutableStateOf(request.command) }
    var editValue by rememberSaveable(request.id) { mutableStateOf(request.command) }
    var isEditing by rememberSaveable(request.id) { mutableStateOf(false) }
    var isSending by rememberSaveable(request.id) { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(null) }
    var showDeleteConfirm by rememberSaveable(request.id) { mutableStateOf(false) }
    val parsedCurl = remember(command) { CurlParser.parse(raw = command) }

    DisposableEffect(store) {
        onDispose { store.close() }
    }

    val scrollState = rememberScrollState()
    CommonScaffold(
        title = "Saved cURL",
        subtitle = request.state,
        palette = palette,
        onBackClick = onBack,
        showScrollJumpControls = true,
        scrollState = scrollState,
    ) { scaffoldPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(scaffoldPadding)
                .verticalScroll(state = scrollState)
                .padding(all = 16.dp),
        ) {
            Text(
                text = if (isEditing) "Edit saved command" else "Request",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            if (isEditing) {
                OutlinedTextField(
                    value = editValue,
                    onValueChange = { editValue = it },
                    label = { Text(text = "cURL command") },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    ),
                    minLines = 8,
                    maxLines = 18,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                SelectionContainer {
                    Text(
                        text = command,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurface,
                    )
                }
            }

            if (!isEditing) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CommonButton(
                        text = "Edit",
                        palette = palette,
                        onClick = {
                            editValue = command
                            isEditing = true
                            lastResult = null
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonButton(
                        text = if (isSending) "Sending..." else "Run cURL",
                        palette = palette,
                        enabled = !isSending && parsedCurl != null,
                        onClick = {
                            val parsed = parsedCurl ?: return@CommonButton
                            isSending = true
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    store.markExecuted(id = request.id)
                                }
                                val log = NetworkLog(
                                    id = UUID.randomUUID().toString(),
                                    method = parsed.method,
                                    url = parsed.url,
                                    requestTimeMillis = System.currentTimeMillis(),
                                    requestHeaders = parsed.headers,
                                    requestBody = parsed.body,
                                )
                                lastResult = withContext(Dispatchers.IO) {
                                    NetworkReplayClient.replay(log = log)
                                }
                                isSending = false
                            }
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Delete saved cURL", color = palette.error)
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CommonButton(
                        text = "Update",
                        palette = palette,
                        enabled = editValue.isNotBlank(),
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    store.update(id = request.id, command = editValue)
                                }
                                command = editValue
                                isEditing = false
                                lastResult = null
                            }
                        },
                        modifier = Modifier.weight(weight = 1f),
                    )
                    TextButton(
                        onClick = {
                            editValue = command
                            isEditing = false
                        },
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(text = "Cancel", color = palette.onSurfaceVariant)
                    }
                }
            }

            lastResult?.let { result ->
                Text(
                    text = result.summary(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (result.isSuccess) palette.success else palette.error,
                )
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteConfirmBottomSheet(
            title = "Delete saved cURL?",
            message = "This saved command will be permanently removed.",
            palette = palette,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    withContext(Dispatchers.IO) { store.delete(request.id) }
                    onBack()
                }
            },
            onDismissRequest = { showDeleteConfirm = false },
        )
    }
}

@Preview(name = "CurlSavedRequestDetailScreen — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun CurlSavedRequestDetailScreenPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlSavedRequestDetailScreen(
            request = CurlSavedRequestRoute(
                id = 1,
                command = "curl -X POST https://api.example.com/users -H 'Authorization: Bearer token' -d '{\"name\":\"Ada\"}'",
                state = "executed",
                updatedAtMillis = 0L,
            ),
            palette = LocalAppTracePalette.current,
            onBack = {},
        )
    }
}
