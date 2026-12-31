package com.apptrace.core.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Complete multi-mode JSON Viewer component supporting Tree, Raw, and Table modes
 * matching Stitch HTML specification 100% pixel-for-pixel.
 */
@Composable
fun CommonMultiModeJsonViewer(
    jsonText: String,
    palette: AppTracePalette = LocalAppTracePalette.current,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    title: String = "Body · JSON",
    initialMode: CommonJsonViewerMode = CommonJsonViewerMode.TREE,
    onCopy: ((text: String) -> Unit)? = null,
) {
    var selectedMode by remember { mutableStateOf(initialMode) }
    var index by remember(jsonText) { mutableStateOf<CompactJsonTreeIndex?>(null) }
    LaunchedEffect(key1 = jsonText) {
        index = CompactJsonTreeParser.parseStreaming(jsonText).index
    }
    val currentIndex = index
    val isJsonParsable = currentIndex != null

    Column(modifier = modifier.fillMaxWidth()) {
        CommonJsonViewerHeader(
            selectedMode = selectedMode,
            palette = palette,
            onModeSelect = { selectedMode = it },
            title = title,
            isJsonParsable = isJsonParsable,
            hasRawText = jsonText.isNotBlank(),
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (currentIndex != null) {
            when (selectedMode) {
                CommonJsonViewerMode.TREE -> {
                    CommonCompactJsonTreeList(
                        index = currentIndex,
                        defaultCollapsed = false,
                        collapsedOverrides = remember(currentIndex) { mutableStateMapOf() },
                        searchQuery = "",
                        palette = palette,
                    )
                }
                CommonJsonViewerMode.RAW -> {
                    CommonCompactJsonTextList(
                        index = currentIndex,
                        defaultCollapsed = false,
                        collapsedOverrides = remember(currentIndex) { mutableStateMapOf() },
                        searchQuery = "",
                        palette = palette,
                    )
                }
                CommonJsonViewerMode.TABLE -> {
                    CommonCompactJsonTableList(
                        index = currentIndex,
                        palette = palette,
                        onCopy = onCopy,
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonMultiModeJsonViewer — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun CommonMultiModeJsonViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sampleJson = """
        {
          "appVersion": "5.0.23-android",
          "retryCount": 0,
          "isDebug": true,
          "channel": { "id": "376a7dabda827434", "name": "BD20008376" },
          "place": [ { "id": "latitude", "name": "23.8305781" } ]
        }
        """.trimIndent()
        CommonMultiModeJsonViewer(
            jsonText = sampleJson,
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
