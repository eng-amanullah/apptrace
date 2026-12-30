package com.apptrace.interfaces.simple.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.findMatchingMockRules
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants
import com.apptrace.interfaces.simple.util.SimplePreviewData
import java.util.UUID

/**
 * Calm Mock rule editor matching Stitch AppTrace Simple "Mock Editor".
 */
@Composable
fun SimpleMockEditorScreen(
    existingRule: MockRule?,
    draft: MockRule?,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onSave: (MockRule) -> Unit,
    onDelete: ((MockRule) -> Unit)?,
    modifier: Modifier = Modifier,
    allRules: List<MockRule> = emptyList(),
    onUnsave: ((List<MockRule>) -> Unit)? = null,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    val seed = existingRule ?: draft
    var method by rememberSaveable(key = seed?.id ?: "new") {
        mutableStateOf(value = seed?.method ?: "GET")
    }
    var pathPattern by rememberSaveable(key = "path_${seed?.id ?: "new"}") {
        mutableStateOf(value = seed?.pathPattern ?: "")
    }
    var statusCode by rememberSaveable(key = "status_${seed?.id ?: "new"}") {
        mutableIntStateOf(value = seed?.statusCode ?: AppTraceConstants.DEFAULT_MOCK_STATUS_CODE)
    }
    var delayMs by rememberSaveable(key = "delay_${seed?.id ?: "new"}") {
        mutableLongStateOf(value = seed?.delayMs ?: 0L)
    }
    var responseBody by rememberSaveable(key = "body_${seed?.id ?: "new"}") {
        mutableStateOf(value = seed?.responseBody ?: SimpleConstants.DEFAULT_MOCK_RESPONSE)
    }

    val methods = listOf("GET", "POST", "PUT", "DELETE")
    val canSave = pathPattern.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            SimpleCircularIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                palette = palette,
                onClick = onBack,
            )
            Text(
                text = stringResource(
                    id = if (existingRule != null) {
                        R.string.apptrace_simple_mock_edit_title
                    } else {
                        R.string.apptrace_simple_mock_new_title
                    },
                ),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
            )
            val matchingRules = remember(
                allRules,
                existingRule?.id,
                method,
                pathPattern,
                statusCode,
                delayMs,
                responseBody,
            ) {
                if (allRules.isEmpty() || pathPattern.isBlank() || method.isBlank()) {
                    emptyList()
                } else {
                    findMatchingMockRules(
                        rules = allRules,
                        candidate = MockRule(
                            id = existingRule?.id.orEmpty(),
                            method = method,
                            pathPattern = pathPattern.trim(),
                            statusCode = statusCode,
                            delayMs = delayMs,
                            responseBody = responseBody,
                            responseHeaders = existingRule?.responseHeaders
                                ?: draft?.responseHeaders
                                ?: mapOf(AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON),
                            enabled = existingRule?.enabled ?: true,
                        ),
                        excludeId = existingRule?.id,
                    )
                }
            }
            val showUnsave = matchingRules.isNotEmpty() && onUnsave != null
            Surface(
                onClick = {
                    if (showUnsave) {
                        onUnsave(matchingRules)
                    } else if (canSave) {
                        onSave(
                            MockRule(
                                id = existingRule?.id ?: "mock_${UUID.randomUUID()}",
                                method = method,
                                pathPattern = pathPattern.trim(),
                                statusCode = statusCode,
                                delayMs = delayMs,
                                responseBody = responseBody,
                                responseHeaders = existingRule?.responseHeaders
                                    ?: draft?.responseHeaders
                                    ?: mapOf(AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON),
                                enabled = existingRule?.enabled ?: true,
                            ),
                        )
                    }
                },
                shape = CircleShape,
                color = when {
                    showUnsave -> palette.errorSoft
                    canSave -> palette.primary
                    else -> palette.disabledContainerColor
                },
            ) {
                Text(
                    text = stringResource(
                        id = if (showUnsave) {
                            R.string.apptrace_unsave_rule
                        } else {
                            R.string.apptrace_simple_action_save
                        },
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        showUnsave -> palette.onErrorSoft
                        canSave -> palette.onPrimary
                        else -> palette.disabledContentColor
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            // When app calls card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_mock_when_calls),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                        methods.forEach { m ->
                            val selected = method == m
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(shape = CircleShape)
                                    .background(
                                        color = if (selected) palette.primaryTint else palette.surfaceContainerLow,
                                    )
                                    .clickable { method = m }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = m,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.onPrimaryTint else palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape = RoundedCornerShape(size = 14.dp))
                            .background(color = palette.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (pathPattern.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.apptrace_simple_mock_path_hint),
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = pathPattern,
                            onValueChange = { pathPattern = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            ),
                            cursorBrush = SolidColor(value = palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Return status 4-button grid
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_mock_return_status),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SimpleConstants.MOCK_STATUS_PRESETS.forEach { code ->
                            val selected = statusCode == code
                            val bg = when {
                                selected && code >= 400 -> palette.errorSoft
                                selected -> palette.primaryTint
                                else -> palette.surfaceContainerLow
                            }
                            val fg = when {
                                selected && code >= 400 -> palette.onErrorSoft
                                selected -> palette.onPrimaryTint
                                else -> palette.onSurfaceVariant
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .clip(shape = RoundedCornerShape(size = 14.dp))
                                    .background(color = bg)
                                    .clickable { statusCode = code }
                                    .padding(vertical = 12.dp),
                            ) {
                                Text(
                                    text = code.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }

            // Add delay 3-segment pill
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_mock_add_delay),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    SimpleSegmentedControl(
                        options = listOf(
                            0L to stringResource(id = R.string.apptrace_simple_mock_delay_0),
                            500L to stringResource(id = R.string.apptrace_simple_mock_delay_500),
                            2_000L to stringResource(id = R.string.apptrace_simple_mock_delay_2000),
                        ),
                        selected = delayMs,
                        palette = palette,
                        onSelect = { delayMs = it },
                    )
                }
            }

            // Response JSON Card
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_mock_response_json),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape = RoundedCornerShape(size = 14.dp))
                            .background(color = palette.surfaceContainerLow)
                            .padding(all = 14.dp),
                    ) {
                        BasicTextField(
                            value = responseBody,
                            onValueChange = { responseBody = it },
                            minLines = 5,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                            ),
                            cursorBrush = SolidColor(value = palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (existingRule != null && onDelete != null) {
                Surface(
                    onClick = { onDelete(existingRule) },
                    shape = CircleShape,
                    color = palette.errorSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_simple_mock_delete),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onErrorSoft,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(height = 20.dp))
        }
    }
}

@Preview(name = "SimpleMockEditorScreen — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleMockEditorScreenLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleMockEditorScreen(
            existingRule = SimplePreviewData.mockRules.first(),
            draft = null,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onSave = {},
            onDelete = {},
        )
    }
}

@Preview(name = "SimpleMockEditorScreen — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleMockEditorScreenDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleMockEditorScreen(
            existingRule = null,
            draft = null,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onSave = {},
            onDelete = null,
        )
    }
}
