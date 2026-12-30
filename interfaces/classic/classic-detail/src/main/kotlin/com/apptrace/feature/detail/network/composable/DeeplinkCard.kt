package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Card rendering a single detected deeplink with scheme badge, target label, URI payload,
 * source path, bordered copy button, and solid primary Navigate button matching Stitch.
 */
@Composable
internal fun DeeplinkCard(
    deeplink: DetectedDeeplink,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWebFallback = deeplink.scheme.contains(other = "http", ignoreCase = true)
    val isActionScheme = deeplink.scheme.contains(other = "recharge", ignoreCase = true) ||
        deeplink.scheme.contains(other = "action", ignoreCase = true)
    val cardIcon = when {
        isWebFallback -> Icons.Rounded.Language
        isActionScheme -> Icons.Rounded.Bolt
        else -> Icons.Rounded.Link
    }
    val iconTint = if (isWebFallback) palette.onSurfaceVariant else palette.primary
    val badgeBg = if (isWebFallback) {
        palette.surfaceContainer
    } else {
        palette.primary.copy(alpha = 0.12f)
    }
    val badgeText = if (isWebFallback) palette.onSurfaceVariant else palette.primary
    val copyShape = RoundedCornerShape(size = 8.dp)

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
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
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Icon(
                        imageVector = cardIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(size = 18.dp),
                    )
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        text = deeplink.url
                            .substringAfter(delimiter = "://")
                            .substringBefore(delimiter = '/')
                            .substringBefore(delimiter = '?')
                            .ifEmpty { "Deeplink Target" },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = "${deeplink.scheme.lowercase(java.util.Locale.US)}://",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(size = 6.dp),
                color = palette.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = deeplink.url,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                Text(
                    text = deeplink.source,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = copyShape,
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .size(size = 32.dp)
                            .clip(shape = copyShape)
                            .clickable {
                                onIntent(
                                    InspectorIntent.CopyText(
                                        label = "Deeplink",
                                        text = deeplink.url,
                                    ),
                                )
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(id = R.string.apptrace_deeplink_copy),
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 16.dp),
                            )
                        }
                    }

                    Button(
                        onClick = { onIntent(InspectorIntent.OpenDeeplink(url = deeplink.url)) },
                        shape = RoundedCornerShape(size = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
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
                            text = stringResource(id = R.string.apptrace_deeplink_navigate),
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "DeeplinkCard — Light", showBackground = true, widthDp = 390)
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
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "DeeplinkCard — Dark", showBackground = true, widthDp = 390)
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
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
