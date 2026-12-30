package com.apptrace.feature.tools.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry

/**
 * Device Tools section for viewing, overriding, and deleting runtime feature flags.
 */
@Composable
internal fun FeatureFlagsSection(palette: AppTracePalette) {
    val flags by FeatureFlagRegistry.flags.collectAsState()
    var newKey by remember { mutableStateOf(value = "") }
    var newVal by remember { mutableStateOf(value = "") }

    ToolsSectionCard(
        title = stringResource(id = R.string.apptrace_tools_flags_section),
        palette = palette,
    ) {
        if (flags.isEmpty()) {
            Text(
                text = stringResource(id = R.string.apptrace_tools_flags_empty),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            flags.forEach { flag ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(weight = 1f).padding(end = 8.dp)) {
                        Text(
                            text = flag.key,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = if (flag.isOverridden) {
                                stringResource(id = R.string.apptrace_tools_flags_override, flag.effectiveValue)
                            } else {
                                stringResource(id = R.string.apptrace_tools_flags_default, flag.defaultValue)
                            },
                            fontSize = 11.sp,
                            color = if (flag.isOverridden) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    ) {
                        if (flag.isBoolean) {
                            val current = flag.effectiveValue.toBooleanStrictOrNull() ?: false
                            Switch(
                                checked = current,
                                onCheckedChange = { FeatureFlagRegistry.setOverride(flag.key, it.toString()) },
                            )
                        } else if (flag.isOverridden) {
                            TextButton(onClick = { FeatureFlagRegistry.clearOverride(flag.key) }) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_tools_flags_reset),
                                    fontSize = 11.sp,
                                    color = palette.error,
                                )
                            }
                        }
                        IconButton(
                            onClick = { FeatureFlagRegistry.remove(key = flag.key) },
                            modifier = Modifier.size(size = 32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(id = R.string.apptrace_action_delete),
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 18.dp),
                            )
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonTextField(
                value = newKey,
                onValueChange = { newKey = it },
                placeholder = AppTraceConstants.LABEL_FLAG_KEY_PLACEHOLDER,
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
            CommonTextField(
                value = newVal,
                onValueChange = { newVal = it },
                placeholder = stringResource(id = R.string.apptrace_tools_flags_value_hint),
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
        }
        CommonButton(
            text = stringResource(id = R.string.apptrace_tools_flags_apply),
            palette = palette,
            enabled = newKey.isNotBlank(),
            onClick = {
                val key = newKey.trim()
                if (key.isNotEmpty()) {
                    FeatureFlagRegistry.setOverride(key, newVal.trim().ifEmpty { "true" })
                    newKey = ""
                    newVal = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(name = "FeatureFlagsSection — Light", showBackground = true)
@Composable
private fun FeatureFlagsSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeatureFlagsSection(palette = LocalAppTracePalette.current)
    }
}

@Preview(name = "FeatureFlagsSection — Dark", showBackground = true)
@Composable
private fun FeatureFlagsSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeatureFlagsSection(palette = LocalAppTracePalette.current)
    }
}
