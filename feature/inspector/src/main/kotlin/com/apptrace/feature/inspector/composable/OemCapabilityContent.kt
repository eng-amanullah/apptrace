package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.island.oem.model.AppTracePresentationMethod
import com.apptrace.core.ui.island.oem.model.OemDynamicIslandCapability
import com.apptrace.core.ui.island.oem.model.OemFeatureStatus
import com.apptrace.core.ui.island.oem.model.OemIntegrationStatus
import com.apptrace.core.ui.island.oem.model.OemLiveActivityFeatureType
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Diagnostic screen displaying device OEM feature capabilities, native Dynamic Island detection,
 * third-party API availability, and recommended AppTrace debugging presentation mode.
 */
@Composable
fun OemCapabilityContent(
    capability: OemDynamicIslandCapability,
    palette: AppTracePalette,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_oem_capability_title),
        subtitle = "${capability.manufacturer} ${capability.model}",
        palette = palette,
        onBackClick = onBackClick,
        showScrollJumpControls = true,
        listState = listState,
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
                item(key = "device_info") {
                    CapabilitySectionCard(
                        title = stringResource(id = R.string.apptrace_oem_section_device),
                        palette = palette,
                    ) {
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_manufacturer), value = capability.manufacturer, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_brand), value = capability.brand, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_model), value = capability.model, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_os_version), value = capability.osVersion, palette = palette)
                    }
                }

                item(key = "oem_feature") {
                    CapabilitySectionCard(
                        title = stringResource(id = R.string.apptrace_oem_section_detection),
                        palette = palette,
                    ) {
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_feature_name), value = capability.featureName, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_type), value = capability.featureType.label, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_detail_status), value = capability.featureStatus.label, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_confidence), value = "${capability.confidenceScore}%", palette = palette)
                    }
                }

                item(key = "integration") {
                    CapabilitySectionCard(
                        title = stringResource(id = R.string.apptrace_oem_section_integration),
                        palette = palette,
                    ) {
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_integration_api), value = capability.integrationStatus.label, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_recommended_mode), value = capability.recommendedPresentation.label, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_region_availability), value = capability.regionAvailability, palette = palette)
                        CapabilityDetailRow(label = stringResource(id = R.string.apptrace_oem_limitations), value = capability.limitations, palette = palette)
                    }
                }
            }
        }
    }

@Composable
private fun CapabilitySectionCard(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.padding(all = 14.dp),
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
            )
            content()
        }
    }
}

@Composable
private fun CapabilityDetailRow(
    label: String,
    value: String,
    palette: AppTracePalette,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = palette.onSurfaceVariant,
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
        )
    }
}

@Preview(name = "OemCapabilityContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OemCapabilityContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        OemCapabilityContent(
            capability = OemDynamicIslandCapability(
                manufacturer = "Xiaomi",
                brand = "Poco",
                model = "23090RA98C",
                osFamily = "HyperOS",
                osVersion = "Android 15 (API 35)",
                featureName = "HyperIsland",
                featureType = OemLiveActivityFeatureType.DYNAMIC_ISLAND,
                featureStatus = OemFeatureStatus.FEATURE_CONFIRMED,
                integrationStatus = OemIntegrationStatus.SYSTEM_APP_ONLY,
                recommendedPresentation = AppTracePresentationMethod.CUSTOM_OVERLAY,
                confidenceScore = 95,
            ),
            palette = LocalAppTracePalette.current,
            onBackClick = {},
        )
    }
}

@Preview(name = "OemCapabilityContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OemCapabilityContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        OemCapabilityContent(
            capability = OemDynamicIslandCapability(
                manufacturer = "Samsung",
                brand = "Samsung",
                model = "Galaxy S24",
                osFamily = "One UI",
                osVersion = "Android 15 (API 35)",
                featureName = "Now Bar",
                featureType = OemLiveActivityFeatureType.LIVE_ACTIVITY_SURFACE,
                featureStatus = OemFeatureStatus.FEATURE_POSSIBLE,
                integrationStatus = OemIntegrationStatus.STANDARD_ANDROID_NOTIFICATION,
                recommendedPresentation = AppTracePresentationMethod.CUSTOM_OVERLAY,
                confidenceScore = 70,
            ),
            palette = LocalAppTracePalette.current,
            onBackClick = {},
        )
    }
}
