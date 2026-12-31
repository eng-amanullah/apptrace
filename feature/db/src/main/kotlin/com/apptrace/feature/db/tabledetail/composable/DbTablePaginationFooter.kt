package com.apptrace.feature.db.tabledetail.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Footer rendered at the bottom of a DB table or preference store list showing loaded
 * vs total counts, a loading spinner during page fetches, and a manual load-next fallback.
 */
@Composable
internal fun DbTablePaginationFooter(
    isPreference: Boolean,
    shownCount: Int,
    totalCount: Int,
    hasMore: Boolean,
    isLoading: Boolean,
    palette: AppTracePalette,
    onLoadNext: () -> Unit,
    modifier: Modifier = Modifier,
    pageSize: Int = AppTraceConstants.DB_TABLE_PAGE_SIZE,
) {
    val countResId = if (isPreference) {
        R.string.apptrace_storage_showing_keys
    } else {
        R.string.apptrace_storage_showing_rows
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(id = countResId, shownCount, totalCount),
            fontSize = 12.sp,
            color = palette.onSurfaceVariant,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        )
        when {
            isLoading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                ) {
                    CircularProgressIndicator(
                        color = palette.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(size = 14.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_storage_loading_more),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            hasMore -> {
                Text(
                    text = stringResource(id = R.string.apptrace_storage_load_next, pageSize),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier.clickable(onClick = onLoadNext),
                )
            }
        }
    }
}

@Preview(name = "DbTablePaginationFooter — Light", showBackground = true, widthDp = 390)
@Composable
private fun DbTablePaginationFooterLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Column {
            DbTablePaginationFooter(
                isPreference = false,
                shownCount = 20,
                totalCount = 250,
                hasMore = true,
                isLoading = false,
                palette = palette,
                onLoadNext = {},
            )
            DbTablePaginationFooter(
                isPreference = true,
                shownCount = 20,
                totalCount = 120,
                hasMore = true,
                isLoading = true,
                palette = palette,
                onLoadNext = {},
            )
        }
    }
}

@Preview(name = "DbTablePaginationFooter — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DbTablePaginationFooterDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Column {
            DbTablePaginationFooter(
                isPreference = false,
                shownCount = 20,
                totalCount = 250,
                hasMore = true,
                isLoading = false,
                palette = palette,
                onLoadNext = {},
            )
            DbTablePaginationFooter(
                isPreference = true,
                shownCount = 45,
                totalCount = 45,
                hasMore = false,
                isLoading = false,
                palette = palette,
                onLoadNext = {},
            )
        }
    }
}
