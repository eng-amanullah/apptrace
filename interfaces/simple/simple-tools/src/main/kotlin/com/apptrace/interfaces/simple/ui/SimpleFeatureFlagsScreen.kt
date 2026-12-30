package com.apptrace.interfaces.simple.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.DeviceInfoCollector
import com.apptrace.feature.tools.devtools.FeatureFlagEntry
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry
import com.apptrace.core.ui.R
import com.apptrace.interfaces.simple.composable.SimpleCircularIconButton
import com.apptrace.interfaces.simple.composable.SimpleSegmentedControl
import com.apptrace.interfaces.simple.composable.SimpleToggleSwitch
import com.apptrace.interfaces.simple.theme.SimplePalette
import com.apptrace.interfaces.simple.util.SimpleConstants

/**
 * Calm Feature Flags & Device screen matching Stitch AppTrace Simple "Feature flags",
 * wired to [FeatureFlagRegistry] and [DeviceInfoCollector].
 */
@Composable
fun SimpleFeatureFlagsScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember(key1 = context) {
        context.getSharedPreferences(SimpleConstants.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var activeEnv by rememberSaveable {
        mutableStateOf(
            value = prefs.getString(SimpleConstants.KEY_ENV_PRESET, SimpleConstants.ENV_PRESETS.first())
                ?: SimpleConstants.ENV_PRESETS.first(),
        )
    }
    val flags by FeatureFlagRegistry.flags.collectAsState()
    val deviceEntries = remember(key1 = context) {
        DeviceInfoCollector.collect(context = context).entries
    }

    SimpleFeatureFlagsContent(
        activeEnv = activeEnv,
        flags = flags,
        deviceEntries = deviceEntries,
        palette = palette,
        onBack = onBack,
        onResetOverrides = {
            flags.forEach { flag -> FeatureFlagRegistry.clearOverride(key = flag.key) }
        },
        onSelectEnv = { env ->
            activeEnv = env
            prefs.edit { putString(SimpleConstants.KEY_ENV_PRESET, env) }
        },
        onToggleFlag = { key, next ->
            FeatureFlagRegistry.setOverride(key = key, value = next.toString())
        },
        modifier = modifier,
    )
}

@Composable
fun SimpleFeatureFlagsContent(
    activeEnv: String,
    flags: List<FeatureFlagEntry>,
    deviceEntries: List<Pair<String, String>>,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onResetOverrides: () -> Unit,
    onSelectEnv: (String) -> Unit,
    onToggleFlag: (key: String, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SyncSystemBarIcons(
        statusBarBackground = palette.surface,
        navigationBarBackground = palette.surface,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            ) {
                SimpleCircularIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.apptrace_simple_detail_back_cd),
                    palette = palette,
                    onClick = onBack,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_simple_flags_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
            }
            SimpleCircularIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(id = R.string.apptrace_simple_flags_reset_cd),
                palette = palette,
                onClick = onResetOverrides,
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            // API Environment Selector Card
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
                        text = stringResource(id = R.string.apptrace_simple_flags_env),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    SimpleSegmentedControl(
                        options = SimpleConstants.ENV_PRESETS.map { it to it },
                        selected = activeEnv,
                        palette = palette,
                        onSelect = onSelectEnv,
                    )
                }
            }

            // Feature Flags Section
            Text(
                text = stringResource(id = R.string.apptrace_simple_flags_section),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )

            if (flags.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(size = 20.dp),
                    color = palette.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_simple_flags_empty),
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(all = 16.dp),
                    )
                }
            } else {
                flags.forEach { flag ->
                    val boolVal = flag.effectiveValue.toBooleanStrictOrNull()
                    Surface(
                        shape = RoundedCornerShape(size = 18.dp),
                        color = palette.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .padding(end = 12.dp),
                            ) {
                                Text(
                                    text = flag.key,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (flag.isOverridden) {
                                        stringResource(id = R.string.apptrace_simple_flags_overridden, flag.defaultValue)
                                    } else {
                                        stringResource(id = R.string.apptrace_simple_flags_default, flag.defaultValue)
                                    },
                                    fontSize = 12.sp,
                                    color = if (flag.isOverridden) palette.primary else palette.onSurfaceVariant,
                                )
                            }
                            if (flag.isBoolean && boolVal != null) {
                                SimpleToggleSwitch(
                                    checked = boolVal,
                                    contentDescription = flag.key,
                                    palette = palette,
                                    onCheckedChange = { next -> onToggleFlag(flag.key, next) },
                                )
                            } else {
                                Text(
                                    text = flag.effectiveValue,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // This Device Card
            Text(
                text = stringResource(id = R.string.apptrace_simple_flags_device),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
            Surface(
                shape = RoundedCornerShape(size = 20.dp),
                color = palette.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    deviceEntries.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = palette.outlineVariant,
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = value,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(height = 20.dp))
        }
    }
}

private val previewFlags = listOf(
    FeatureFlagEntry("checkout_v2_enabled", "false", overrideValue = "true", isBoolean = true),
    FeatureFlagEntry("biometric_prompt_enabled", "true", isBoolean = true),
    FeatureFlagEntry("feed_page_size", "25", isBoolean = false),
)

private val previewDeviceEntries = listOf(
    "Device" to "Google Pixel 9 Pro",
    "Android" to "15 (API 35)",
    "Version" to "2.4.0 (240)",
)

@Preview(name = "SimpleFeatureFlagsContent — Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleFeatureFlagsContentLightPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.LIGHT,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFeatureFlagsContent(
            activeEnv = "Staging",
            flags = previewFlags,
            deviceEntries = previewDeviceEntries,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onResetOverrides = {},
            onSelectEnv = {},
            onToggleFlag = { _, _ -> },
        )
    }
}

@Preview(name = "SimpleFeatureFlagsContent — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SimpleFeatureFlagsContentDarkPreview() {
    AppTraceTheme(
        themeMode = AppTraceThemeMode.DARK,
        lightPalette = SimplePalette.Light,
        darkPalette = SimplePalette.Dark,
    ) {
        SimpleFeatureFlagsContent(
            activeEnv = "Prod",
            flags = previewFlags,
            deviceEntries = previewDeviceEntries,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onResetOverrides = {},
            onSelectEnv = {},
            onToggleFlag = { _, _ -> },
        )
    }
}
