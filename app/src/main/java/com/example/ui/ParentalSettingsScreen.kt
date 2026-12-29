package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import java.util.Locale

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ParentalSettingsScreen(
    viewModel: LauncherViewModel,
    onCloseSettings: () -> Unit
) {
    BackHandler {
        onCloseSettings()
    }

    var activeTab by remember { mutableStateOf(ParentalTab.APP_RESTRICTIONS) }
    val uiState by viewModel.uiState.collectAsState()

    if (uiState is LauncherUiState.Success) {
        val successState = uiState as LauncherUiState.Success
        val settings = successState.settings
        val recentLogs = successState.recentLogs
        val apps = successState.apps

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .onPreviewKeyEvent {
                    viewModel.touchParentSessionActivity()
                    false
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            viewModel.touchParentSessionActivity()
                        }
                    }
                }
        ) {
            val isCompact = maxWidth < 720.dp

            if (isCompact) {
                // Adaptive layout for Compact screens / Phone Portrait / Narrow windows
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // TOP BAR
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_header_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Close button with minimum touch target of 48.dp
                        IconButton(
                            onClick = onCloseSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.btn_exit_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // HORIZONTAL SCROLLABLE TABS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ParentalTab.entries.forEach { tab ->
                            var isTabFocused by remember { mutableStateOf(false) }
                            val isSelected = activeTab == tab
                            val tabBg = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isTabFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                            val textColor = when {
                                isSelected -> Color.White
                                isTabFocused -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            }

                            Row(
                                modifier = Modifier
                                    .testTag("settings_tab_${tab.name.lowercase(Locale.ROOT)}")
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tabBg)
                                    .border(
                                        width = if (isTabFocused || isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else if (isTabFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .onFocusChanged { isTabFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        viewModel.touchParentSessionActivity()
                                        activeTab = tab
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(tab.titleRes),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = textColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                    )

                    // CONTENT AREA
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(16.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 }) togetherWith fadeOut(tween(140))
                            },
                            label = "settingsTabContent"
                        ) { tab ->
                            when (tab) {
                                ParentalTab.APP_RESTRICTIONS -> AppRestrictionsTab(apps = apps, viewModel = viewModel)
                                ParentalTab.SCREENTIME_LIMIT -> ScreentimeLimitsTab(settings = settings, viewModel = viewModel)
                                ParentalTab.BEDTIME_SCHEDULE -> BedtimeScheduleTab(settings = settings, viewModel = viewModel)
                                ParentalTab.THEME_APPEARANCE -> ThemeAppearanceTab(settings = settings, viewModel = viewModel)
                                ParentalTab.SUPERVISION_LOGS -> SupervisionLogsTab(recentLogs = recentLogs, viewModel = viewModel)
                                ParentalTab.PIN_CONFIGURATION -> PinConfigurationTab(settings = settings, viewModel = viewModel)
                            }
                        }
                    }
                }
            } else {
                // Expanded / Landscape / Tablet / TV Master-Detail Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // LEFT COLUMN: Navigation Tabs
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(260.dp)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                            )
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_header_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }

                        // Tabs List
                        ParentalTab.entries.forEach { tab ->
                            var isTabFocused by remember { mutableStateOf(false) }
                            val isSelected = activeTab == tab
                            val tabBg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isTabFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(160),
                                label = "sidebarTabBg_${tab.name}"
                            )
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> Color.White
                                    isTabFocused -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                },
                                animationSpec = tween(160),
                                label = "sidebarTabText_${tab.name}"
                            )
                            val tabScale by animateFloatAsState(
                                targetValue = if (isTabFocused) 1.03f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "sidebarTabScale_${tab.name}"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_tab_${tab.name.lowercase(Locale.ROOT)}")
                                    .scale(tabScale)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tabBg)
                                    .border(
                                        width = if (isTabFocused && !isSelected) 1.5.dp else 0.dp,
                                        color = if (isTabFocused && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .onFocusChanged { isTabFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        viewModel.touchParentSessionActivity()
                                        activeTab = tab
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(tab.titleRes),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Exit settings tab button
                        var isExitFocused by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_exit_button")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isExitFocused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .onFocusChanged { isExitFocused = it.isFocused }
                                .focusable()
                                .clickable { onCloseSettings() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = if (isExitFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.btn_exit_settings),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isExitFocused) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    // RIGHT COLUMN: Content Panel matching selected tab
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .padding(24.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 }) togetherWith fadeOut(tween(140))
                            },
                            label = "settingsTabContent"
                        ) { tab ->
                            when (tab) {
                                ParentalTab.APP_RESTRICTIONS -> AppRestrictionsTab(apps = apps, viewModel = viewModel)
                                ParentalTab.SCREENTIME_LIMIT -> ScreentimeLimitsTab(settings = settings, viewModel = viewModel)
                                ParentalTab.BEDTIME_SCHEDULE -> BedtimeScheduleTab(settings = settings, viewModel = viewModel)
                                ParentalTab.THEME_APPEARANCE -> ThemeAppearanceTab(settings = settings, viewModel = viewModel)
                                ParentalTab.SUPERVISION_LOGS -> SupervisionLogsTab(recentLogs = recentLogs, viewModel = viewModel)
                                ParentalTab.PIN_CONFIGURATION -> PinConfigurationTab(settings = settings, viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class ParentalTab(@param:StringRes val titleRes: Int, val icon: ImageVector) {
    APP_RESTRICTIONS(R.string.tab_app_guard, Icons.Default.Block),
    SCREENTIME_LIMIT(R.string.tab_screentime, Icons.Default.Timer),
    BEDTIME_SCHEDULE(R.string.tab_bedtime, Icons.Default.Bedtime),
    THEME_APPEARANCE(R.string.tab_theme, Icons.Default.Palette),
    SUPERVISION_LOGS(R.string.tab_activity, Icons.AutoMirrored.Filled.List),
    PIN_CONFIGURATION(R.string.tab_security, Icons.Default.Lock)
}
