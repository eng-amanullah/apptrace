package com.apptrace.feature.db.tabledetail.composable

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Footer rendered at the bottom of a DB table or preference store list showing loaded
 * vs total counts and a loading spinner while the next page auto-fetches on scroll.
 */
@Composable
internal fun DbTablePaginationFooter(
    isPreference: Boolean,
    shownCount: Int,
    totalCount: Int,
    isLoading: Boolean,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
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
        if (isLoading) {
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
                shownCount = 100,
                totalCount = 250,
                isLoading = false,
                palette = palette,
            )
            DbTablePaginationFooter(
                isPreference = true,
                shownCount = 100,
                totalCount = 220,
                isLoading = true,
                palette = palette,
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
                shownCount = 100,
                totalCount = 250,
                isLoading = true,
                palette = palette,
            )
            DbTablePaginationFooter(
                isPreference = true,
                shownCount = 45,
                totalCount = 45,
                isLoading = false,
                palette = palette,
            )
        }
    }
}
