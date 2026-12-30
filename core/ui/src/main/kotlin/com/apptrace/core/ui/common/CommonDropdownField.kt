package com.apptrace.core.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable Material 3 dropdown menu selector matching the standard [CommonTextField] style.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommonDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (option: String) -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable (String) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(value = false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        CommonTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = label.ifEmpty { null },
            palette = palette,
            leadingIcon = leadingContent?.let { content -> { content(selectedValue) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(type = MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = palette.surface,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        ) {
                            if (leadingContent != null) {
                                leadingContent(option)
                            } else {
                                Text(
                                    text = option,
                                    color = if (option == selectedValue) palette.primary else palette.onSurface,
                                    fontWeight = if (option == selectedValue) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview(name = "CommonDropdownField — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonDropdownFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonDropdownField(
            label = "HTTP Method",
            selectedValue = "GET",
            options = listOf("GET", "POST", "PUT", "DELETE"),
            onOptionSelected = {},
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "CommonDropdownField — Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonDropdownFieldDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonDropdownField(
            label = "",
            selectedValue = "POST",
            options = listOf("GET", "POST", "PUT", "DELETE"),
            onOptionSelected = {},
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
