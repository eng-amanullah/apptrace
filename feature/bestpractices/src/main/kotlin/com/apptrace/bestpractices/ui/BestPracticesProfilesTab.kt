package com.apptrace.bestpractices.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.bestpractices.AnalysisProfile
import com.apptrace.domain.bestpractices.CustomRulePack

@Composable
internal fun BestPracticesProfilesTab(
    profiles: List<AnalysisProfile>,
    activeProfile: AnalysisProfile,
    customPacks: List<CustomRulePack>,
    palette: AppTracePalette,
    onSelectProfile: (AnalysisProfile) -> Unit,
    onImportCustomPack: (String) -> Unit,
    onToggleCustomPack: (String, Boolean) -> Unit,
    onRemoveCustomPack: (String) -> Unit,
) {
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        item(key = "profiles_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                    Text(
                        text = "ANALYSIS PROFILES",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = palette.primary,
                    )
                    Text(
                        text = "Select an architecture profile or import custom declarative rule packs.",
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showImportDialog = !showImportDialog }) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = "Import Rule Pack",
                        tint = palette.primary,
                    )
                }
            }
        }

        if (showImportDialog) {
            item(key = "import_dialog_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceContainerLow),
                    shape = RoundedCornerShape(size = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Text(
                            text = "IMPORT DECLARATIVE RULE PACK (JSON)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        OutlinedTextField(
                            value = importText,
                            onValueChange = { importText = it },
                            placeholder = { Text(text = """{"packId":"team-pack","name":"Team Rules","rules":[]}""") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { showImportDialog = false }) {
                                Text(text = "Cancel")
                            }
                            Button(
                                onClick = {
                                    if (importText.isNotBlank()) {
                                        runCatching { onImportCustomPack(importText) }
                                        importText = ""
                                        showImportDialog = false
                                    }
                                },
                            ) {
                                Text(text = "Import Pack")
                            }
                        }
                    }
                }
            }
        }

        item(key = "profiles_list_title") {
            Text(
                text = "BUILT-IN & CUSTOM PROFILES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
            )
        }

        items(
            items = profiles,
            key = { prof -> prof.id },
        ) { profile ->
            val isSelected = profile.id == activeProfile.id
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) palette.primary else dividerColor,
                ),
                onClick = { onSelectProfile(profile) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.primary,
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = profile.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = profile.strictness,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.primary,
                            )
                        }
                        Text(
                            text = profile.description,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (customPacks.isNotEmpty()) {
            item(key = "custom_packs_title") {
                HorizontalDivider(thickness = 1.dp, color = dividerColor)
                Text(
                    text = "IMPORTED CUSTOM RULE PACKS (${customPacks.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            items(
                items = customPacks,
                key = { pack -> pack.packId },
            ) { pack ->
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = pack.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "${pack.rules.size} rules · Author: ${pack.author}",
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Row {
                            TextButton(onClick = { onToggleCustomPack(pack.packId, !pack.enabled) }) {
                                Text(text = if (pack.enabled) "Disable" else "Enable")
                            }
                            TextButton(onClick = { onRemoveCustomPack(pack.packId) }) {
                                Text(text = "Delete", color = palette.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
