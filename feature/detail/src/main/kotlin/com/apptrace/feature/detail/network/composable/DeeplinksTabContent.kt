package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Orchestrates the Deeplinks tab layout: loading shimmer, empty state, header summary bar,
 * and scrollable card list with position-configurable scroll controls.
 */
@Composable
internal fun DeeplinksTabContent(
    deeplinks: List<DetectedDeeplink>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    isLoading: Boolean = false,
) {
    var customUriText by remember(key1 = deeplinks) { mutableStateOf(value = deeplinks.firstOrNull()?.url ?: "") }

    if (isLoading) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(all = 16.dp),
        ) {
            CommonJsonShimmer(palette = palette)
        }
    } else if (deeplinks.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(all = 24.dp),
        ) {
            CommonEmptyState(
                icon = Icons.Rounded.LinkOff,
                title = stringResource(id = R.string.apptrace_deeplink_none_title),
                subtitle = stringResource(id = R.string.apptrace_deeplink_none_subtitle),
                palette = palette,
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(color = palette.surface),
        ) {
            DeeplinksHeaderBar(
                count = deeplinks.size,
                palette = palette,
            )

            Box(
                modifier = Modifier
                    .weight(weight = 1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = deeplinks,
                        key = { item -> item.url },
                    ) { deeplink ->
                        DeeplinkCard(
                            deeplink = deeplink,
                            palette = palette,
                            onIntent = { intent ->
                                if (intent is InspectorIntent.OpenDeeplink) {
                                    customUriText = intent.url
                                }
                                onIntent(intent)
                            },
                        )
                    }
                }
            }

            DeeplinksTesterBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                customUriText = customUriText,
                palette = palette,
                onUriTextChange = { customUriText = it },
                onLaunch = { url -> onIntent(InspectorIntent.OpenDeeplink(url = url)) },
            )
        }
    }
}

@Preview(name = "DeeplinksTabContent — Light", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun DeeplinksTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeeplinksTabContent(
            deeplinks = listOf(
                DetectedDeeplink(url = "cockpit://offers/detail?packId=POQ-88412", scheme = "cockpit", source = "$.data.offers[0].actionUrl"),
                DetectedDeeplink(url = "grameenphone://recharge?msisdn=01711004829", scheme = "grameenphone", source = "$.data.quickActions[0].deepLink"),
                DetectedDeeplink(url = "https://cockpit.grameenphone.com/stage/eligibility", scheme = "https", source = "Response Header (Location)"),
            ),
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "DeeplinksTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun DeeplinksTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeeplinksTabContent(
            deeplinks = listOf(
                DetectedDeeplink(url = "cockpit://offers/detail?packId=POQ-88412", scheme = "cockpit", source = "$.data.offers[0].actionUrl"),
                DetectedDeeplink(url = "grameenphone://recharge?msisdn=01711004829", scheme = "grameenphone", source = "$.data.quickActions[0].deepLink"),
            ),
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
