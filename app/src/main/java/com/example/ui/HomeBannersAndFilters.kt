package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale

/**
 * Compact living-room routine strip displaying today's chore completion progress bar
 * and the child's consecutive balanced-viewing streak badge.
 */
@Composable
fun DailyRoutineStrip(
    routine: DailyRoutineSummary,
    onOpenChoreBonus: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (routine.totalChores <= 0 && routine.balancedViewingStreakDays <= 0) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_routine_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (routine.totalChores > 0) {
            val choreProgress = (routine.choresCompletedToday.toFloat() / routine.totalChores.toFloat()).coerceIn(0f, 1f)
            val animatedChoreProgress by animateFloatAsState(
                targetValue = choreProgress,
                animationSpec = tween(400),
                label = "choreProgressAnim"
            )
            var isChoreFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("chore_progress_pill")
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isChoreFocused) Color(0xFFF59E0B).copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    )
                    .border(
                        width = if (isChoreFocused) 2.dp else 1.dp,
                        color = if (isChoreFocused) Color(0xFFF59E0B) else Color(0xFFF59E0B).copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .onFocusChanged { isChoreFocused = it.isFocused }
                    .focusable()
                    .clickable(onClick = onOpenChoreBonus)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.routine_chores_progress,
                            routine.choresCompletedToday,
                            routine.totalChores
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedChoreProgress)
                                .clip(CircleShape)
                                .background(if (choreProgress >= 1f) AccentGreen else Color(0xFFF59E0B))
                        )
                    }
                }
            }
        }

        val hasStreak = routine.balancedViewingStreakDays > 0
        Row(
            modifier = Modifier
                .testTag("viewing_streak_badge")
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (hasStreak) AccentGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                )
                .border(
                    width = 1.dp,
                    color = if (hasStreak) AccentGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = null,
                tint = if (hasStreak) AccentGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (hasStreak) {
                    stringResource(R.string.routine_streak_days, routine.balancedViewingStreakDays)
                } else {
                    stringResource(R.string.routine_streak_start)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (hasStreak) AccentGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun BedtimeWindDownBanner(
    visible: Boolean,
    minutesUntilBedtime: Int,
    isDimmingEnabled: Boolean,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + expandVertically(),
        exit = fadeOut(tween(200)) + shrinkVertically()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bedtime_wind_down_banner")
                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.14f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isDimmingEnabled) Icons.Default.BrightnessLow else Icons.Default.Bedtime,
                    contentDescription = stringResource(R.string.bedtime_warning_cd),
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDimmingEnabled) {
                            stringResource(R.string.bedtime_wind_down_banner_title, minutesUntilBedtime)
                        } else {
                            stringResource(R.string.bedtime_warning_title, minutesUntilBedtime)
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isDimmingEnabled) {
                            stringResource(R.string.bedtime_wind_down_banner_sub)
                        } else {
                            stringResource(R.string.bedtime_warning_subtitle)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.btn_dismiss),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B)
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun RatingAndSharePromptBanners(
    showRatingSuggestion: Boolean,
    showShareSuggestion: Boolean,
    onDismissRating: (permanent: Boolean) -> Unit,
    onRateNow: () -> Unit,
    onDismissShare: (permanent: Boolean) -> Unit,
    onShareNow: () -> Unit
) {
    AnimatedVisibility(
        visible = showRatingSuggestion,
        enter = fadeIn(tween(240)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rating_prompt_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        )
                        Text(
                            text = stringResource(R.string.rating_prompt_subtitle),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onDismissRating(true) }) {
                        Text(stringResource(R.string.btn_dont_ask_again), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = { onDismissRating(false) }) {
                        Text(stringResource(R.string.btn_later), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = onRateNow,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.btn_rate_now), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.White))
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = !showRatingSuggestion && showShareSuggestion,
        enter = fadeIn(tween(240)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AccentGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_prompt_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        )
                        Text(
                            text = stringResource(R.string.share_prompt_subtitle),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onDismissShare(true) }) {
                        Text(stringResource(R.string.btn_dont_ask_again), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = { onDismissShare(false) }) {
                        Text(stringResource(R.string.btn_later), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = onShareNow,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.btn_share_app), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.White))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeworkModeBanner(
    visible: Boolean,
    onTurnOffClicked: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + expandVertically(),
        exit = fadeOut(tween(160)) + shrinkVertically()
    ) {
        var isFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("homework_mode_banner")
                .clip(RoundedCornerShape(14.dp))
                .background(AccentGreen.copy(alpha = if (isFocused) 0.24f else 0.14f))
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Color.White else AccentGreen.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp)
                )
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onTurnOffClicked)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.School,
                contentDescription = stringResource(R.string.homework_mode_title),
                tint = AccentGreen,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.homework_mode_active_banner),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AccentGreen.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.homework_mode_turn_off),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                )
            }
        }
    }
}

@Composable
internal fun HomeFilterAndSearchBar(
    selectedCategory: String,
    searchQuery: String,
    isSearchActive: Boolean,
    searchFocusRequester: FocusRequester,
    appSortOrder: String,
    homeLayoutMode: String,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearOrCloseSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleSortOrder: () -> Unit
) {
    val categories = listOf("All", "Streaming", "Games", "Educational", "Productivity", "Other")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var isSearchToggleFocused by remember { mutableStateOf(false) }
        val searchToggleScale by animateFloatAsState(
            targetValue = if (isSearchToggleFocused) 1.08f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "searchToggleScale"
        )
        val searchHighlighted = isSearchActive || searchQuery.isNotEmpty()
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(36.dp)
                .scale(searchToggleScale)
                .testTag("search_toggle_button")
                .clip(RoundedCornerShape(20.dp))
                .background(
                    when {
                        searchHighlighted -> MaterialTheme.colorScheme.primary
                        isSearchToggleFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    }
                )
                .border(
                    width = if (isSearchToggleFocused) 2.dp else 1.dp,
                    color = if (isSearchToggleFocused || searchHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(20.dp)
                )
                .onFocusChanged { isSearchToggleFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onToggleSearch)
                .padding(horizontal = if (searchQuery.isNotEmpty() && !isSearchActive) 12.dp else 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = stringResource(R.string.search_toggle_cd),
                    tint = if (searchHighlighted) Color.White else if (isSearchToggleFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
                if (searchQuery.isNotEmpty() && !isSearchActive) {
                    Text(
                        text = searchQuery,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        categories.forEach { cat ->
            val isSelected = selectedCategory.equals(cat, ignoreCase = true)
            var isChipFocused by remember { mutableStateOf(false) }
            val chipScale by animateFloatAsState(
                targetValue = if (isChipFocused) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "catChipScale_$cat"
            )
            val chipBg by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isChipFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                },
                animationSpec = tween(160),
                label = "catChipBg_$cat"
            )
            val chipTextColor by animateColorAsState(
                targetValue = when {
                    isSelected -> Color.White
                    isChipFocused -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                },
                animationSpec = tween(160),
                label = "catChipText_$cat"
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .scale(chipScale)
                    .testTag("category_chip_${cat.lowercase(Locale.ROOT)}")
                    .clip(RoundedCornerShape(20.dp))
                    .background(chipBg)
                    .border(
                        width = if (isChipFocused) 2.dp else 1.dp,
                        color = if (isChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .onFocusChanged { isChipFocused = it.isFocused }
                    .focusable()
                    .clickable { onSelectCategory(cat) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val catIcon = when (cat) {
                    "Streaming" -> Icons.Default.Tv
                    "Games" -> Icons.Default.SportsEsports
                    "Educational" -> Icons.Default.School
                    "Productivity" -> Icons.Default.CheckCircle
                    "Other" -> Icons.Default.Category
                    else -> Icons.Default.GridView
                }
                Icon(imageVector = catIcon, contentDescription = null, tint = chipTextColor, modifier = Modifier.size(16.dp))
                Text(
                    text = getCategoryLabel(cat),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = chipTextColor
                    )
                )
            }
        }

        val isGridMode = homeLayoutMode.equals("GRID", ignoreCase = true)
        var isLayoutChipFocused by remember { mutableStateOf(false) }
        val layoutChipScale by animateFloatAsState(
            targetValue = if (isLayoutChipFocused) 1.08f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "layoutChipScale"
        )
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .scale(layoutChipScale)
                .testTag("home_layout_toggle")
                .clip(RoundedCornerShape(20.dp))
                .background(
                    when {
                        isGridMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        isLayoutChipFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    }
                )
                .border(
                    width = if (isLayoutChipFocused) 2.dp else 1.dp,
                    color = if (isLayoutChipFocused || isGridMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(20.dp)
                )
                .onFocusChanged { isLayoutChipFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onToggleLayoutMode)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isGridMode) Icons.Default.GridView else Icons.Default.ViewAgenda,
                contentDescription = stringResource(R.string.home_layout_toggle_cd),
                tint = if (isGridMode || isLayoutChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(if (isGridMode) R.string.home_layout_grid_short else R.string.home_layout_rows_short),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (isGridMode || isLayoutChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
            )
        }

        val isMostUsedSort = appSortOrder.equals("MOST_USED", ignoreCase = true)
        var isSortChipFocused by remember { mutableStateOf(false) }
        val sortChipScale by animateFloatAsState(
            targetValue = if (isSortChipFocused) 1.08f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "sortChipScale"
        )
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .scale(sortChipScale)
                .testTag("sort_order_toggle")
                .clip(RoundedCornerShape(20.dp))
                .background(
                    when {
                        isMostUsedSort -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                        isSortChipFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    }
                )
                .border(
                    width = if (isSortChipFocused) 2.dp else 1.dp,
                    color = if (isSortChipFocused || isMostUsedSort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(20.dp)
                )
                .onFocusChanged { isSortChipFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onToggleSortOrder)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = stringResource(R.string.sort_toggle_cd),
                tint = if (isMostUsedSort || isSortChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(if (isMostUsedSort) R.string.appearance_sort_most_used else R.string.appearance_sort_az),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (isMostUsedSort || isSortChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
            )
        }
    }

    AnimatedVisibility(
        visible = isSearchActive,
        enter = fadeIn(tween(180)) + expandVertically(),
        exit = fadeOut(tween(140)) + shrinkVertically()
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    stringResource(R.string.search_apps_placeholder),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                IconButton(
                    onClick = onClearOrCloseSearch,
                    modifier = Modifier.testTag("search_clear_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("collapsible_search_input")
                .focusRequester(searchFocusRequester)
        )
    }
}

@Composable
internal fun HomeSectionHeaderRow(
    showPinnedSplit: Boolean,
    isBypassed: Boolean,
    parentAutoLockRemainingMs: Long,
    onLockParentSession: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = when {
                showPinnedSplit -> stringResource(R.string.section_pinned_favorites)
                isBypassed -> stringResource(R.string.your_favorites_parent)
                else -> stringResource(R.string.your_favorites)
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                letterSpacing = 1.5.sp
            ),
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )

        if (isBypassed) {
            val autoLockMins = if (parentAutoLockRemainingMs >= 0L) {
                ((parentAutoLockRemainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            } else {
                0
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .clickable(onClick = onLockParentSession)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(imageVector = Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = if (autoLockMins > 0) {
                        stringResource(R.string.parent_autolock_badge, autoLockMins)
                    } else {
                        stringResource(R.string.unrestricted_session)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
