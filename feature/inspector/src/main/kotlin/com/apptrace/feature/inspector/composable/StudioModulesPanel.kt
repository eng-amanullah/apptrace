package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.version.AppTraceVersion
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.DeviceStudioModuleSpec
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry

/**
 * Fallback module list shown inside Device Studio when no plugin tab is active.
 */
@Composable
internal fun StudioModulesPanel(
    knownSpecs: List<DeviceStudioModuleSpec>,
    installedPlugins: List<DeviceStudioPlugin>,
    disabledKeys: Set<String>,
    palette: AppTracePalette,
    onToggleEnabled: (key: String, enabled: Boolean) -> Unit,
    onOpenPlugin: (key: String) -> Unit,
    onCopyDependency: (spec: DeviceStudioModuleSpec) -> Unit,
) {
    val installedByKey = remember(key1 = installedPlugins) {
        installedPlugins.associateBy { it.key }
    }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    LazyColumn(
        contentPadding = PaddingValues(all = 0.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "studio_modules_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_studio_optional_modules),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = palette.primary,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_studio_optional_modules_subtitle),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        itemsIndexed(
            items = knownSpecs,
            key = { index, spec -> "${spec.key}_$index" },
        ) { _, spec ->
            val plugin = installedByKey[spec.key]
            val isInstalled = plugin != null
            val isEnabled = isInstalled && spec.key !in disabledKeys
            val depLine =
                """debugImplementation("${AppTraceVersion.GROUP}:${spec.artifactId}:${AppTraceVersion.NAME}")"""

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = plugin?.icon ?: Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = if (isEnabled) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 24.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        ) {
                            Text(
                                text = spec.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    id = when {
                                        isEnabled -> R.string.apptrace_status_active_upper
                                        isInstalled -> R.string.apptrace_status_disabled_upper
                                        else -> R.string.apptrace_status_not_added_upper
                                    },
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isEnabled -> palette.success
                                    isInstalled -> palette.warning
                                    else -> palette.onSurfaceVariant
                                },
                            )
                        }
                        Text(
                            text = spec.description,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }

                if (isInstalled) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isEnabled) {
                            TextButton(
                                onClick = { onOpenPlugin(spec.key) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_studio_open),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            }
                        }
                        TextButton(
                            onClick = { onToggleEnabled(spec.key, !isEnabled) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (isEnabled) R.string.apptrace_hide else R.string.apptrace_show,
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isEnabled) palette.onSurfaceVariant else palette.primary,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(width = 1.dp, color = dividerColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = depLine,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .padding(end = 8.dp),
                            )
                            TextButton(
                                onClick = { onCopyDependency(spec) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(size = 14.dp),
                                )
                                Text(
                                    text = stringResource(id = R.string.apptrace_studio_copy),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
    }
}

@Preview(name = "StudioModulesPanel — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun StudioModulesPanelLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        StudioModulesPanel(
            knownSpecs = DeviceStudioRegistry.knownModules,
            installedPlugins = emptyList(),
            disabledKeys = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleEnabled = { _, _ -> },
            onOpenPlugin = {},
            onCopyDependency = {},
        )
    }
}

@Preview(name = "StudioModulesPanel — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun StudioModulesPanelDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        StudioModulesPanel(
            knownSpecs = DeviceStudioRegistry.knownModules,
            installedPlugins = emptyList(),
            disabledKeys = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleEnabled = { _, _ -> },
            onOpenPlugin = {},
            onCopyDependency = {},
        )
    }
}
