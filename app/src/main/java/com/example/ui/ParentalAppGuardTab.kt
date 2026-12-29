package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Tab to manage app blocklists, categories, pinned favorites, and per-app daily limits.
 */
@Composable
fun AppRestrictionsTab(
    apps: List<LauncherAppItem>,
    viewModel: LauncherViewModel
) {
    var selectedFilterCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Streaming", "Games", "Educational", "Productivity", "Other")

    val filteredApps = if (selectedFilterCategory == "All") {
        apps
    } else {
        apps.filter { it.category.equals(selectedFilterCategory, ignoreCase = true) }
    }

    val availableCategories = listOf("Streaming", "Games", "Educational", "Productivity", "Other")

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.app_guard_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        )
        Text(
            text = stringResource(R.string.app_guard_desc),
            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Category Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                var isCatFocused by remember { mutableStateOf(false) }
                val isSelected = selectedFilterCategory == cat
                val chipBg = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isCatFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }

                val catLabel = when (cat) {
                    "All" -> stringResource(R.string.category_all)
                    "Streaming" -> stringResource(R.string.category_streaming)
                    "Games" -> stringResource(R.string.category_games)
                    "Educational" -> stringResource(R.string.category_educational)
                    "Productivity" -> stringResource(R.string.category_productivity)
                    else -> stringResource(R.string.category_other)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(chipBg)
                        .border(
                            width = if (isCatFocused || isSelected) 1.5.dp else 1.dp,
                            color = if (isCatFocused) Color.White else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .onFocusChanged { isCatFocused = it.isFocused }
                        .focusable()
                        .clickable { selectedFilterCategory = cat }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = catLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected || isCatFocused) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }

        // Quick batch action buttons (e.g. Block Games / Allow Educational)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var isBlockGamesFocused by remember { mutableStateOf(false) }
            val anyGamesBlocked = apps.any { it.category.equals("Games", ignoreCase = true) && it.isBlocked }

            Button(
                onClick = {
                    viewModel.setCategoryBlocked("Games", !anyGamesBlocked)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBlockGamesFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .onFocusChanged { isBlockGamesFocused = it.isFocused }
                    .border(
                        width = 1.dp,
                        color = if (isBlockGamesFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = if (isBlockGamesFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (anyGamesBlocked) stringResource(R.string.btn_unblock_all_games) else stringResource(R.string.btn_block_all_games),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isBlockGamesFocused) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            var isAllowEduFocused by remember { mutableStateOf(false) }
            Button(
                onClick = {
                    viewModel.setCategoryBlocked("Educational", false)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAllowEduFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .onFocusChanged { isAllowEduFocused = it.isFocused }
                    .border(
                        width = 1.dp,
                        color = if (isAllowEduFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = if (isAllowEduFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_allow_all_educational),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isAllowEduFocused) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredApps, key = { it.packageName }) { app ->
                var isRowFocused by remember { mutableStateOf(false) }
                val cachedIcon = remember(app.packageName, app.icon) { drawableToImageBitmap(app.icon) }
                val usedMinutesToday = (app.usageTodayMs / 60_000L).toInt()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isRowFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                        .border(
                            width = if (isRowFocused) 2.dp else 1.dp,
                            color = if (isRowFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .onFocusChanged { isRowFocused = it.isFocused }
                        .focusable()
                        .clickable { viewModel.toggleAppBlocked(app.packageName, !app.isBlocked) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = cachedIcon,
                            contentDescription = null,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (usedMinutesToday > 0) {
                            val usageText = if (app.dailyLimitMinutes > 0) {
                                stringResource(R.string.app_limit_used_of_limit, usedMinutesToday, app.dailyLimitMinutes)
                            } else {
                                stringResource(R.string.app_limit_used_today, usedMinutesToday)
                            }
                            Text(
                                text = usageText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (app.isDailyLimitReached) Color(0xFFF43F5E) else MaterialTheme.colorScheme.primary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("app_usage_today_${app.packageName}")
                            )
                        }
                    }

                    // Clickable Category Badge that cycles categories when clicked
                    var isBadgeFocused by remember { mutableStateOf(false) }
                    val currentCat = app.category.ifEmpty { "Other" }
                    val catColor = when (currentCat) {
                        "Games" -> AccentOrange
                        "Educational" -> AccentGreen
                        "Streaming" -> MaterialTheme.colorScheme.primary
                        "Productivity" -> Color(0xFF0EA5E9)
                        else -> Color(0xFF8B5CF6)
                    }

                    val currentCatLabel = when (currentCat) {
                        "Streaming" -> stringResource(R.string.category_streaming)
                        "Games" -> stringResource(R.string.category_games)
                        "Educational" -> stringResource(R.string.category_educational)
                        "Productivity" -> stringResource(R.string.category_productivity)
                        else -> stringResource(R.string.category_other)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(catColor.copy(alpha = if (isBadgeFocused) 0.35f else 0.15f))
                            .border(1.dp, if (isBadgeFocused) Color.White else catColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .onFocusChanged { isBadgeFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                val currentIndex = availableCategories.indexOf(currentCat)
                                val nextIndex = (currentIndex + 1).rem(availableCategories.size)
                                val nextCategory = availableCategories[nextIndex]
                                viewModel.updateAppCategory(app.packageName, nextCategory)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when (currentCat) {
                                    "Games" -> Icons.Default.SportsEsports
                                    "Educational" -> Icons.Default.School
                                    "Streaming" -> Icons.Default.Tv
                                    "Productivity" -> Icons.Default.Work
                                    else -> Icons.Default.Category
                                },
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = currentCatLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = catColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Per-app daily time limit cycle chip (Off -> 15 -> 30 -> 45 -> 60 -> 90 -> 120m)
                    val appLimitSteps = listOf(0, 15, 30, 45, 60, 90, 120)
                    val limitContext = LocalContext.current
                    var isLimitChipFocused by remember { mutableStateOf(false) }
                    val limitLabel = if (app.dailyLimitMinutes > 0) {
                        stringResource(R.string.app_limit_label_mins, app.dailyLimitMinutes)
                    } else {
                        stringResource(R.string.app_limit_label_off)
                    }
                    val limitCd = stringResource(R.string.app_limit_cycle_cd, app.appName)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    app.isDailyLimitReached -> Color(0xFFF43F5E).copy(alpha = 0.18f)
                                    app.dailyLimitMinutes > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                }
                            )
                            .border(
                                width = if (isLimitChipFocused) 2.dp else 1.dp,
                                color = when {
                                    isLimitChipFocused -> Color.White
                                    app.isDailyLimitReached -> Color(0xFFF43F5E).copy(alpha = 0.7f)
                                    app.dailyLimitMinutes > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .semantics { contentDescription = limitCd }
                            .testTag("app_limit_btn_${app.packageName}")
                            .onFocusChanged { isLimitChipFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                viewModel.touchParentSessionActivity()
                                val currentIdx = appLimitSteps.indexOf(app.dailyLimitMinutes)
                                val nextLimit = appLimitSteps[(currentIdx + 1) % appLimitSteps.size]
                                viewModel.setAppDailyLimit(app.packageName, nextLimit)
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = when {
                                    app.isDailyLimitReached -> Color(0xFFF43F5E)
                                    app.dailyLimitMinutes > 0 -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = limitLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        app.isDailyLimitReached -> Color(0xFFF43F5E)
                                        app.dailyLimitMinutes > 0 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                                    }
                                )
                            )
                        }
                    }

                    if (app.usageTodayMs > 0L) {
                        IconButton(
                            onClick = {
                                viewModel.touchParentSessionActivity()
                                viewModel.resetAppTodayUsage(app.packageName)
                                Toast.makeText(
                                    limitContext,
                                    limitContext.getString(R.string.toast_app_usage_reset, app.appName),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.testTag("app_limit_reset_btn_${app.packageName}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = stringResource(R.string.app_limit_reset_cd, app.appName),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            viewModel.touchParentSessionActivity()
                            viewModel.toggleAppPinned(app.packageName, !app.isPinned)
                        },
                        modifier = Modifier.testTag("pin_app_btn_${app.packageName}")
                    ) {
                        Icon(
                            imageVector = if (app.isPinned) Icons.Default.Star else Icons.Default.StarOutline,
                            contentDescription = if (app.isPinned) stringResource(R.string.app_dialog_unpin) else stringResource(R.string.app_dialog_pin),
                            tint = if (app.isPinned) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Switch(
                        checked = app.isBlocked,
                        onCheckedChange = {
                            viewModel.touchParentSessionActivity()
                            viewModel.toggleAppBlocked(app.packageName, it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentOrange,
                            checkedTrackColor = AccentOrange.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        }
    }
}
