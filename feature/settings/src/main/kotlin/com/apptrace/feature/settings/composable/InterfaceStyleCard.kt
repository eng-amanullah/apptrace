package com.apptrace.feature.settings.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Dynamic Settings section allowing users to switch between any registered
 * [AppTraceInterfaceSpec] plugins. Automatically hides when 0 or 1 interface is registered.
 */
@Composable
internal fun InterfaceStyleCard(
    interfaces: List<AppTraceInterfaceSpec>,
    selectedId: String,
    palette: AppTracePalette,
    onSelectId: (id: String) -> Unit,
) {
    if (interfaces.size <= 1) return

    val activeId = interfaces.firstOrNull { it.id.equals(other = selectedId, ignoreCase = true) }?.id
        ?: interfaces.firstOrNull { it.isDefault }?.id
        ?: interfaces.firstOrNull()?.id
        ?: return

    SettingsSection(
        title = stringResource(id = R.string.apptrace_settings_interface_section),
        palette = palette,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_settings_interface_subtitle),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
            interfaces.chunked(size = 2).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowItems.forEach { spec ->
                        val isSelected = activeId.equals(other = spec.id, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(size = 12.dp),
                            color = if (isSelected) palette.primaryTint else palette.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) palette.primary else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(weight = 1f)
                                .clickable { onSelectId(spec.id) },
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier.padding(all = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(id = spec.titleRes),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) palette.primary else palette.onSurface,
                                )
                                Text(
                                    text = stringResource(id = spec.descriptionRes),
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(weight = 1f))
                    }
                }
            }
        }
    }
}

private val previewInterfaces = listOf(
    AppTraceInterfaceSpec(
        id = "style_a",
        titleRes = R.string.apptrace_settings_interface_section,
        descriptionRes = R.string.apptrace_settings_interface_subtitle,
        lightPalette = AppTracePalette.Light,
        darkPalette = AppTracePalette.Dark,
        isDefault = true,
    ),
    AppTraceInterfaceSpec(
        id = "style_b",
        titleRes = R.string.apptrace_settings_interface_title,
        descriptionRes = R.string.apptrace_settings_interface_subtitle,
        lightPalette = AppTracePalette.Light,
        darkPalette = AppTracePalette.Dark,
    ),
)

@Preview(name = "InterfaceStyleCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun InterfaceStyleCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        InterfaceStyleCard(
            interfaces = previewInterfaces,
            selectedId = "style_a",
            palette = LocalAppTracePalette.current,
            onSelectId = {},
        )
    }
}

@Preview(
    name = "InterfaceStyleCard — Dark",
    showBackground = true,
    backgroundColor = 0xFF11131C,
    widthDp = 390,
)
@Composable
private fun InterfaceStyleCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        InterfaceStyleCard(
            interfaces = previewInterfaces,
            selectedId = "style_b",
            palette = LocalAppTracePalette.current,
            onSelectId = {},
        )
    }
}
