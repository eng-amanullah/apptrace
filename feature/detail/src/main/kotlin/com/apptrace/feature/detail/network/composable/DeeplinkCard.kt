package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Card rendering a single detected deeplink with scheme badge, target label, URI payload, source path, and Copy/Navigate buttons.
 */
@Composable
internal fun DeeplinkCard(
    deeplink: DetectedDeeplink,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val cardIcon = when {
        deeplink.scheme.contains(other = "http") -> Icons.Rounded.Language
        deeplink.scheme.contains(other = "recharge") || deeplink.scheme.contains(other = "action") -> Icons.Rounded.Bolt
        else -> Icons.Rounded.Link
    }

    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = dividerColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Icon(
                        imageVector = cardIcon,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 18.dp),
                    )
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 16.dp),
                        text = deeplink.url.substringAfter(delimiter = "://").substringBefore(delimiter = '/').substringBefore(delimiter = '?').ifEmpty { "Deeplink Target" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(size = 4.dp),
                    color = palette.primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "${deeplink.scheme.lowercase()}://",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(size = 4.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = dividerColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = deeplink.url,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = deeplink.source,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                Row(
                    modifier = Modifier
                        .padding(start = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onIntent(InspectorIntent.CopyText(label = "Deeplink", text = deeplink.url)) },
                        contentPadding = PaddingValues(all = 6.dp),
                        modifier = Modifier.size(size = 32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Deeplink",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 16.dp),
                        )
                    }

                    OutlinedButton(
                        onClick = { onIntent(InspectorIntent.OpenDeeplink(url = deeplink.url)) },
                        contentPadding = PaddingValues(all = 6.dp),
                        modifier = Modifier.size(size = 32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Copy Deeplink",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 16.dp),
                        )
                    }

                    /*Button(
                        onClick = { onIntent(InspectorIntent.OpenDeeplink(url = deeplink.url)) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.onPrimary,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(size = 15.dp),
                        )
                        Text(
                            text = "Navigate",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }*/
                }
            }
        }
    }
}

@Preview(name = "DeeplinkCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun DeeplinkCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeeplinkCard(
            deeplink = DetectedDeeplink(
                url = "cockpit://offers/detail?packId=POQ-88412",
                scheme = "cockpit",
                source = "$.data.offers[0].actionUrl",
            ),
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "DeeplinkCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun DeeplinkCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeeplinkCard(
            deeplink = DetectedDeeplink(
                url = "grameenphone://recharge?msisdn=01711004829",
                scheme = "grameenphone",
                source = "$.data.quickActions[0].deepLink",
            ),
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
