package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppsOutage
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale

@Composable
internal fun HomeEmptyAppsState(
    hasActiveFilter: Boolean,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AppsOutage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(54.dp)
            )
            Text(
                text = stringResource(R.string.no_apps_found_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = stringResource(R.string.no_apps_found_desc),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                textAlign = TextAlign.Center
            )
            if (hasActiveFilter) {
                var isResetFilterFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onResetFilters,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("reset_filters_button")
                        .onFocusChanged { isResetFilterFocused = it.isFocused }
                        .border(
                            width = if (isResetFilterFocused) 2.dp else 0.dp,
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_reset_filters),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeCategoryRowsView(
    visibleApps: List<LauncherAppItem>,
    recentlyUsedApps: List<LauncherAppItem>,
    pinnedApps: List<LauncherAppItem>,
    isCompact: Boolean,
    gridDensity: String,
    isBypassed: Boolean,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val tileRowWidth = when (gridDensity.uppercase(Locale.ROOT)) {
        "COMPACT" -> if (isCompact) 82.dp else 94.dp
        "LARGE" -> if (isCompact) 114.dp else 132.dp
        else -> if (isCompact) 94.dp else 110.dp
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_category_rows_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (recentlyUsedApps.isNotEmpty()) {
            item(key = "cat_row_recent") {
                HorizontalCategoryRowSection(
                    title = stringResource(R.string.category_row_recent),
                    icon = Icons.Default.History,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    rowTag = "category_row_recent",
                    keyPrefix = "recent_row",
                    apps = recentlyUsedApps,
                    tileWidth = tileRowWidth,
                    isCompact = isCompact,
                    gridDensity = gridDensity,
                    isBypassed = isBypassed,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp
                )
            }
        }

        if (pinnedApps.isNotEmpty()) {
            item(key = "cat_row_pinned") {
                HorizontalCategoryRowSection(
                    title = stringResource(R.string.category_row_pinned),
                    icon = Icons.Default.Star,
                    iconTint = Color(0xFFF59E0B),
                    rowTag = "category_row_pinned",
                    keyPrefix = "pinned_row",
                    apps = pinnedApps,
                    tileWidth = tileRowWidth,
                    isCompact = isCompact,
                    gridDensity = gridDensity,
                    isBypassed = isBypassed,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp
                )
            }
        }

        val rowCategories = listOf(
            Triple("Streaming", R.string.category_row_streaming, Icons.Default.Tv),
            Triple("Educational", R.string.category_row_educational, Icons.Default.School),
            Triple("Games", R.string.category_row_games, Icons.Default.SportsEsports),
            Triple("Productivity", R.string.category_row_productivity, Icons.Default.CheckCircle),
            Triple("Other", R.string.category_row_other, Icons.Default.Category)
        )
        rowCategories.forEach { (catKey, titleRes, catIcon) ->
            val catApps = visibleApps.filter { it.category.equals(catKey, ignoreCase = true) }
            if (catApps.isNotEmpty()) {
                item(key = "cat_row_$catKey") {
                    HorizontalCategoryRowSection(
                        title = stringResource(titleRes),
                        icon = catIcon,
                        iconTint = MaterialTheme.colorScheme.primary,
                        rowTag = "category_row_${catKey.lowercase(Locale.ROOT)}",
                        keyPrefix = catKey,
                        apps = catApps,
                        tileWidth = tileRowWidth,
                        isCompact = isCompact,
                        gridDensity = gridDensity,
                        isBypassed = isBypassed,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalCategoryRowSection(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    rowTag: String,
    keyPrefix: String,
    apps: List<LauncherAppItem>,
    tileWidth: Dp,
    isCompact: Boolean,
    gridDensity: String,
    isBypassed: Boolean,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(rowTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            lazyItems(apps, key = { "${keyPrefix}_${it.packageName}" }) { app ->
                LauncherAppGridTile(
                    app = app,
                    isCompact = isCompact,
                    gridDensity = gridDensity,
                    isBypassed = isBypassed,
                    onLaunch = { onLaunchApp(app) },
                    onLongPress = { onLongPressApp(app) },
                    modifier = Modifier.width(tileWidth)
                )
            }
        }
    }
}

@Composable
internal fun HomeClassicGridView(
    recentlyUsedApps: List<LauncherAppItem>,
    showRecentlyUsedStrip: Boolean,
    showPinnedSplit: Boolean,
    pinnedApps: List<LauncherAppItem>,
    remainingApps: List<LauncherAppItem>,
    isCompact: Boolean,
    gridDensity: String,
    isBypassed: Boolean,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridMinSize = when (gridDensity.uppercase(Locale.ROOT)) {
        "COMPACT" -> if (isCompact) 76.dp else 94.dp
        "LARGE" -> if (isCompact) 108.dp else 142.dp
        else -> if (isCompact) 88.dp else 112.dp
    }
    val tileRowWidth = when (gridDensity.uppercase(Locale.ROOT)) {
        "COMPACT" -> if (isCompact) 82.dp else 94.dp
        "LARGE" -> if (isCompact) 114.dp else 132.dp
        else -> if (isCompact) 94.dp else 110.dp
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = gridMinSize),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_classic_grid")
    ) {
        if (showRecentlyUsedStrip && recentlyUsedApps.isNotEmpty()) {
            item(
                span = { GridItemSpan(maxLineSpan) },
                key = "grid_recent_strip"
            ) {
                HorizontalCategoryRowSection(
                    title = stringResource(R.string.category_row_recent),
                    icon = Icons.Default.History,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    rowTag = "category_row_recent",
                    keyPrefix = "grid_recent",
                    apps = recentlyUsedApps,
                    tileWidth = tileRowWidth,
                    isCompact = isCompact,
                    gridDensity = gridDensity,
                    isBypassed = isBypassed,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp
                )
            }
        }

        if (showPinnedSplit) {
            items(pinnedApps, key = { "pinned_${it.packageName}" }) { app ->
                LauncherAppGridTile(
                    app = app,
                    isCompact = isCompact,
                    gridDensity = gridDensity,
                    isBypassed = isBypassed,
                    onLaunch = { onLaunchApp(app) },
                    onLongPress = { onLongPressApp(app) },
                    modifier = Modifier.animateItem()
                )
            }

            if (remainingApps.isNotEmpty()) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    key = "section_all_apps_header"
                ) {
                    Text(
                        text = stringResource(R.string.section_all_apps),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            letterSpacing = 1.5.sp
                        ),
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                    )
                }
            }
        }

        items(remainingApps, key = { it.packageName }) { app ->
            LauncherAppGridTile(
                app = app,
                isCompact = isCompact,
                gridDensity = gridDensity,
                isBypassed = isBypassed,
                onLaunch = { onLaunchApp(app) },
                onLongPress = { onLongPressApp(app) },
                modifier = Modifier.animateItem()
            )
        }
    }
}
