package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ParentalSettings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

@Composable
fun getCategoryLabel(category: String): String {
    return when (category.lowercase(Locale.ROOT)) {
        "all" -> stringResource(R.string.category_all)
        "streaming" -> stringResource(R.string.category_streaming)
        "games" -> stringResource(R.string.category_games)
        "educational" -> stringResource(R.string.category_educational)
        "productivity" -> stringResource(R.string.category_productivity)
        else -> stringResource(R.string.category_other)
    }
}

@Composable
fun LauncherHomeScreen(
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val isBypassed by viewModel.isParentBypassed.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val selectedCategory = viewModel.selectedCategory

    // Clock and Date State (cached SimpleDateFormat + live minute tracking for bedtime banner)
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    var currentTime by remember { mutableStateOf(timeFormatter.format(Date())) }
    var currentMinutesOfDay by remember {
        val cal = Calendar.getInstance()
        mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForOptions by remember { mutableStateOf<LauncherAppItem?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            currentTime = timeFormatter.format(now)
            val cal = Calendar.getInstance().apply { time = now }
            currentMinutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            delay(10000) // Update clock every 10 seconds
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background),
                    radius = 1200f
                )
            )
    ) {
        when (val state = uiState) {
            is LauncherUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is LauncherUiState.Success -> {
                val settings = state.settings
                val showOnboarding = !settings.hasCompletedOnboarding || viewModel.showOnboardingOverride
                val isLocked = state.isLocked && !isBypassed && !showOnboarding
                val activeScreenMode = when {
                    showOnboarding -> "ONBOARDING"
                    isLocked -> "LOCKED"
                    viewModel.showParentalSettings -> "SETTINGS"
                    else -> "HOME"
                }

                AnimatedContent(
                    targetState = activeScreenMode,
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "launcherScreenTransition"
                ) { mode ->
                // 0. First-launch / replay TV Onboarding & Parental Supervision Notice
                if (mode == "ONBOARDING") {
                    OnboardingScreen(
                        initialThemeMode = settings.themeMode,
                        initialDailyLimitMinutes = settings.dailyLimitMinutes,
                        onPreviewThemeChange = { previewMode ->
                            viewModel.setThemeMode(previewMode)
                        },
                        onComplete = { chosenTheme, chosenLimit, chosenPin ->
                            viewModel.completeOnboarding(
                                themeMode = chosenTheme,
                                dailyLimitMinutes = chosenLimit,
                                customPin = chosenPin
                            )
                        }
                    )
                }
                // 1. If currently locked under bedtime or screentime rules, render full-screen block overlay
                else if (mode == "LOCKED") {
                    FullscreenLockOverlay(
                        reason = state.lockReason,
                        onBypassClicked = {
                            viewModel.pinPromptSuccessCallback = {
                                viewModel.bypassLockWithParentSession()
                            }
                            viewModel.showPinPromptForSettings = true
                        }
                    )
                }
                // 2. If parental settings panel is requested, open settings dashboard
                else if (mode == "SETTINGS") {
                    ParentalSettingsScreen(
                        viewModel = viewModel,
                        onCloseSettings = {
                            viewModel.lockParentSession()
                        }
                    )
                }
                // 3. Main television dashboard
                else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isCompact = maxWidth < 600.dp
                        val isWideEnoughForClock = maxWidth >= 360.dp
                        val horizontalPad = if (isCompact) 16.dp else 24.dp
                        val verticalPad = if (isCompact) 12.dp else 14.dp

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = horizontalPad, vertical = verticalPad),
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                        ) {
                            // TOP STATUS BAR (Clock, Profile avatar, Screentime Tracker, settings cog)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCompact) 48.dp else 52.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                            // Profile Avatar & Info
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                val defaultProfile = stringResource(R.string.default_profile_name)
                                val profileName = settings.profileName.ifEmpty { defaultProfile }
                                val initialLetter = profileName.firstOrNull()?.uppercaseChar()?.toString() ?: defaultProfile.take(1).uppercase()
                                // Rounded Avatar with initial letter
                                Box(
                                    modifier = Modifier
                                        .size(if (isCompact) 36.dp else 40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF6366F1).copy(alpha = 0.2f))
                                        .border(1.dp, Color(0xFF6366F1).copy(alpha = 0.3f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initialLetter,
                                        style = (if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF818CF8)
                                        )
                                    )
                                }
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = stringResource(R.string.greeting_user, profileName),
                                        style = (if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isBypassed) stringResource(R.string.profile_parent) else stringResource(R.string.profile_kid),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Right Side: Online Status, Clock, Theme Toggle & Settings
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 14.dp)
                            ) {
                                // Online Status Pill
                                if (!isCompact) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981)) // emerald-500
                                        )
                                        Text(
                                            text = stringResource(R.string.status_online),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                }

                                // Clock Text (hidden only on extremely narrow screen under 360dp to preserve touch buttons)
                                if (isWideEnoughForClock || !isCompact) {
                                    Text(
                                        text = currentTime,
                                        style = (if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge).copy(
                                            fontWeight = FontWeight.Light,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            letterSpacing = (-0.5).sp
                                        )
                                    )
                                }

                                // Theme Toggle Button (Light / Dark Mode switch for living room ambient conditions)
                                var isThemeBtnFocused by remember { mutableStateOf(false) }
                                val themeBtnScale by animateFloatAsState(
                                    targetValue = if (isThemeBtnFocused) 1.15f else 1.0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "themeBtnScale"
                                )
                                val isLightMode = themeMode == "LIGHT"
                                 Box(
                                    modifier = Modifier
                                        .size(if (isCompact) 36.dp else 38.dp)
                                        .scale(themeBtnScale)
                                        .clip(CircleShape)
                                        .background(if (isThemeBtnFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = if (isThemeBtnFocused) 2.dp else 1.dp,
                                            color = if (isThemeBtnFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .onFocusChanged { isThemeBtnFocused = it.isFocused }
                                        .focusable()
                                        .clickable {
                                            viewModel.toggleThemeMode()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLightMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                        contentDescription = if (isLightMode) stringResource(R.string.switch_to_dark_mode) else stringResource(R.string.switch_to_light_mode),
                                        tint = if (isThemeBtnFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Settings Button
                                var isSettingsFocused by remember { mutableStateOf(false) }
                                val settingsScale by animateFloatAsState(
                                    targetValue = if (isSettingsFocused) 1.15f else 1.0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "settingsBtnScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(if (isCompact) 36.dp else 38.dp)
                                        .scale(settingsScale)
                                        .clip(CircleShape)
                                        .background(if (isSettingsFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = if (isSettingsFocused) 2.dp else 1.dp,
                                            color = if (isSettingsFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .onFocusChanged { isSettingsFocused = it.isFocused }
                                        .focusable()
                                        .clickable {
                                            viewModel.pinPromptSuccessCallback = {
                                                viewModel.bypassLockWithParentSession()
                                                viewModel.showParentalSettings = true
                                            }
                                            viewModel.showPinPromptForSettings = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = stringResource(R.string.parent_settings),
                                        tint = if (isSettingsFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Parental Supervision Active Dashboard (Elegant M3 Card representation)
                        var isDashFocused by remember { mutableStateOf(false) }
                        val dashScale by animateFloatAsState(
                            targetValue = if (isDashFocused) 1.015f else 1.0f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "dashScale"
                        )
                        val totalLimitMinutes = settings.dailyLimitMinutes
                        val totalLimitMs = totalLimitMinutes * 60 * 1000L
                        val remainingMs = state.remainingScreentimeMs
                        val progress = if (totalLimitMinutes > 0) (remainingMs.toFloat() / totalLimitMs).coerceIn(0f, 1f) else 1f
                        val remainingText = when {
                            isBypassed -> stringResource(R.string.unlimited_session)
                            totalLimitMinutes == 0 -> stringResource(R.string.unlimited_play)
                            else -> {
                                val remainingMins = (remainingMs / (60 * 1000L)).toInt()
                                val remainingSecs = ((remainingMs % (60 * 1000L)) / 1000L).toInt()
                                if (remainingMins > 0) stringResource(R.string.remaining_mins_short, remainingMins) else stringResource(R.string.remaining_secs_short, remainingSecs)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(dashScale)
                                .onFocusChanged { isDashFocused = it.isFocused }
                                .focusable()
                                .clickable {
                                    if (totalLimitMinutes > 0 && !isBypassed) {
                                        viewModel.pinPromptSuccessCallback = {
                                            viewModel.grantBonusScreentime(15) // Grant 15 mins bonus
                                            Toast.makeText(context, context.getString(R.string.toast_added_screentime), Toast.LENGTH_SHORT).show()
                                        }
                                        viewModel.showPinPromptForSettings = true
                                    }
                                }
                                .border(
                                    width = if (isDashFocused) 2.dp else 1.dp,
                                    color = if (isDashFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val bedtimeDisplayHour = if (settings.bedtimeStartHour > 12) settings.bedtimeStartHour - 12 else (if (settings.bedtimeStartHour == 0) 12 else settings.bedtimeStartHour)
                                val bedtimeFormatted = stringResource(
                                    if (settings.bedtimeStartHour >= 12) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                                    bedtimeDisplayHour,
                                    settings.bedtimeStartMinute
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isBypassed) stringResource(R.string.supervisor_override_active) else stringResource(R.string.supervision_active),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!isCompact) {
                                            Text(
                                                text = stringResource(R.string.next_break_bedtime_bullet, bedtimeFormatted),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = remainingText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                        }

                                        if (totalLimitMinutes > 0 && !isBypassed) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.btn_ask_more_time),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        letterSpacing = 0.5.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Elegant smooth animated linear progress bar with dynamic urgency color
                                if (totalLimitMinutes > 0 && !isBypassed) {
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = progress,
                                        animationSpec = tween(durationMillis = 500),
                                        label = "screentimeProgress"
                                    )
                                    val remainingMinutes = (remainingMs / (60 * 1000L)).toInt()
                                    val barColorStart by animateColorAsState(
                                        targetValue = when {
                                            remainingMinutes <= 5 -> Color(0xFFF43F5E)
                                            remainingMinutes <= 15 -> Color(0xFFF59E0B)
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        animationSpec = tween(400),
                                        label = "screentimeBarColor"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedProgress)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(barColorStart, MaterialTheme.colorScheme.secondary)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        val bedtimeStartTotalMins = settings.bedtimeStartHour * 60 + settings.bedtimeStartMinute
                        val minutesUntilBedtime = if (bedtimeStartTotalMins >= currentMinutesOfDay) {
                            bedtimeStartTotalMins - currentMinutesOfDay
                        } else {
                            (24 * 60 - currentMinutesOfDay) + bedtimeStartTotalMins
                        }

                        val isBedtimeNow = viewModel.isBedtimeActive(settings)
                        val todayWarningKey = settings.lastActiveDate
                        val showBedtimeWarning = !isBedtimeNow &&
                            !isLocked &&
                            !isBypassed &&
                            minutesUntilBedtime in 1..15 &&
                            viewModel.bedtimeWarningDismissedForDay != todayWarningKey

                        AnimatedVisibility(
                            visible = showBedtimeWarning,
                            enter = fadeIn(tween(240)) + expandVertically(),
                            exit = fadeOut(tween(200)) + shrinkVertically()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp)),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFF59E0B).copy(alpha = 0.12f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bedtime,
                                        contentDescription = stringResource(R.string.bedtime_warning_cd),
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(
                                                R.string.bedtime_warning_title,
                                                minutesUntilBedtime
                                            ),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = stringResource(R.string.bedtime_warning_subtitle),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.dismissBedtimeWarning(todayWarningKey) }
                                    ) {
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

                        // Low-frequency, non-intrusive Rating & Sharing Suggestions (30+ launches & 14-day cooldown)
                        val showRatingSuggestion = viewModel.shouldShowRatingPrompt(settings)
                        val showShareSuggestion = viewModel.shouldShowSharePrompt(settings)

                        AnimatedVisibility(
                            visible = showRatingSuggestion,
                            enter = fadeIn(tween(240)) + expandVertically(),
                            exit = fadeOut(tween(180)) + shrinkVertically()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFF59E0B),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.rating_prompt_title),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            Text(
                                                text = stringResource(R.string.rating_prompt_subtitle),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                )
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { viewModel.dismissRatingPrompt(permanent = true) }) {
                                            Text(stringResource(R.string.btn_dont_ask_again), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        TextButton(onClick = { viewModel.dismissRatingPrompt(permanent = false) }) {
                                            Text(stringResource(R.string.btn_later), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Button(
                                            onClick = { viewModel.rateApp(context) },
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
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = AccentGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.share_prompt_title),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            Text(
                                                text = stringResource(R.string.share_prompt_subtitle),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                )
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { viewModel.dismissSharePrompt(permanent = true) }) {
                                            Text(stringResource(R.string.btn_dont_ask_again), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        TextButton(onClick = { viewModel.dismissSharePrompt(permanent = false) }) {
                                            Text(stringResource(R.string.btn_later), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Button(
                                            onClick = { viewModel.shareApp(context) },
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

                        // CATEGORY & SEARCH FILTER BAR (Unified TV Horizontal Strip)
                        var isSearchActive by remember { mutableStateOf(false) }
                        val searchFocusRequester = remember { FocusRequester() }

                        BackHandler(enabled = isSearchActive || searchQuery.isNotEmpty()) {
                            searchQuery = ""
                            isSearchActive = false
                        }

                        LaunchedEffect(isSearchActive) {
                            if (isSearchActive) {
                                try {
                                    searchFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                            }
                        }

                        val categories = listOf("All", "Streaming", "Games", "Educational", "Productivity", "Other")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Search pill / field
                            if (isSearchActive) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text(stringResource(R.string.search_apps_placeholder), color = Color.Gray, style = MaterialTheme.typography.bodySmall) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) },
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            if (searchQuery.isNotEmpty()) searchQuery = "" else isSearchActive = false
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search), tint = Color.LightGray, modifier = Modifier.size(16.dp))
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
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .width(220.dp)
                                        .focusRequester(searchFocusRequester)
                                )
                            } else {
                                var isSearchBtnFocused by remember { mutableStateOf(false) }
                                val searchScale by animateFloatAsState(targetValue = if (isSearchBtnFocused) 1.08f else 1.0f)
                                Row(
                                    modifier = Modifier
                                        .scale(searchScale)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else if (isSearchBtnFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                        )
                                        .border(
                                            width = if (isSearchBtnFocused) 2.dp else 1.dp,
                                            color = if (isSearchBtnFocused || searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .onFocusChanged { isSearchBtnFocused = it.isFocused }
                                        .focusable()
                                        .clickable { isSearchActive = true }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.search_apps_placeholder),
                                        tint = if (isSearchBtnFocused || searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) searchQuery else stringResource(R.string.search_apps_placeholder),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (searchQuery.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSearchBtnFocused || searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                                        )
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.clear_search),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { searchQuery = "" }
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
                                        .scale(chipScale)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(chipBg)
                                        .border(
                                            width = if (isChipFocused) 2.dp else 1.dp,
                                            color = if (isChipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .onFocusChanged { isChipFocused = it.isFocused }
                                        .focusable()
                                        .clickable {
                                            viewModel.selectCategory(cat)
                                        }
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
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = null,
                                        tint = chipTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = getCategoryLabel(cat),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = chipTextColor
                                        )
                                    )
                                }
                            }
                        }

                        // FILTER & HERO ROW
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBypassed) stringResource(R.string.your_favorites_parent) else stringResource(R.string.your_favorites),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    letterSpacing = 1.5.sp
                                ),
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )

                            if (isBypassed) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(text = stringResource(R.string.unrestricted_session), style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary))
                                }
                            }
                        }

                        // Filter out blocked apps if in Kids Mode and match category + search
                        val visibleApps = (if (isBypassed) {
                            state.apps
                        } else {
                            state.apps.filter { !it.isBlocked }
                        }).filter { app ->
                            app.appName.contains(searchQuery, ignoreCase = true) &&
                            (selectedCategory == "All" || app.category.equals(selectedCategory, ignoreCase = true))
                        }

                        if (visibleApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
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
                                    if (searchQuery.isNotEmpty() || selectedCategory != "All") {
                                        var isResetFilterFocused by remember { mutableStateOf(false) }
                                        Button(
                                            onClick = {
                                                searchQuery = ""
                                                isSearchActive = false
                                                viewModel.selectCategory("All")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .padding(top = 6.dp)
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
                        } else {
                            // APPLICATIONS GRID (Adaptive grid layout with TV focus and mobile touch support)
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isCompact) 88.dp else 112.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(visibleApps, key = { it.packageName }) { app ->
                                    val cachedBitmap = remember(app.packageName, app.icon) {
                                        drawableToImageBitmap(app.icon)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem()
                                    ) {
                                        TvFocusableCard(
                                            onClick = {
                                                if (app.isBlocked && !isBypassed) {
                                                    // Require parent PIN to bypass blocked app
                                                    viewModel.pinPromptSuccessCallback = {
                                                        launchApp(context, app, viewModel)
                                                    }
                                                    viewModel.showPinPromptForSettings = true
                                                } else {
                                                    launchApp(context, app, viewModel)
                                                }
                                            },
                                            onLongClick = {
                                                selectedAppForOptions = app
                                            },
                                            modifier = Modifier
                                                .size(if (isCompact) 78.dp else 94.dp),
                                            testTag = "app_item_${app.packageName}"
                                        ) { isFocused ->
                                            val iconScale by animateFloatAsState(
                                                targetValue = if (isFocused) 1.08f else 1.0f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                                label = "appIconScale"
                                            )
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Image(
                                                    bitmap = cachedBitmap,
                                                    contentDescription = app.appName,
                                                    modifier = Modifier
                                                        .size(if (isCompact) 40.dp else 48.dp)
                                                        .scale(iconScale)
                                                        .clip(RoundedCornerShape(12.dp))
                                                )
                                            }

                                            // Draw restricted small icon badge if blocked
                                            if (app.isBlocked) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(20.dp)
                                                        .background(AccentOrange, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = stringResource(R.string.app_blocked_badge),
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                                        )

                                        Text(
                                            text = getCategoryLabel(app.category),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                }
            }
        }

        // 4. Secure 4-digit PIN pad prompt overlay with inline shake feedback
        if (viewModel.showPinPromptForSettings) {
            TvPinPadDialog(
                title = stringResource(R.string.pin_dialog_title_auth),
                errorText = stringResource(R.string.toast_invalid_pin),
                errorTrigger = viewModel.pinErrorTrigger,
                onDismiss = {
                    viewModel.showPinPromptForSettings = false
                    viewModel.pinPromptSuccessCallback = null
                    viewModel.pinErrorTrigger = 0
                },
                onPinEntered = { pin ->
                    viewModel.verifyPin(
                        enteredPin = pin,
                        onCorrect = {
                            viewModel.showPinPromptForSettings = false
                            viewModel.pinErrorTrigger = 0
                            viewModel.pinPromptSuccessCallback?.invoke()
                            viewModel.pinPromptSuccessCallback = null
                        },
                        onIncorrect = {
                            viewModel.pinErrorTrigger += 1
                            Toast.makeText(context, context.getString(R.string.toast_invalid_pin), Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                onForgotPinClicked = {
                    viewModel.showPinPromptForSettings = false
                    viewModel.pinErrorTrigger = 0
                    viewModel.showPinRecoveryDialog = true
                }
            )
        }

        // 5. TV PIN Recovery Dialog via Registered Email
        if (viewModel.showPinRecoveryDialog) {
            val registeredEmail = (uiState as? LauncherUiState.Success)?.settings?.recoveryEmail ?: ""
            TvPinRecoveryDialog(
                registeredEmail = registeredEmail,
                onDismiss = {
                    viewModel.showPinRecoveryDialog = false
                },
                onRequestOtp = { onGenerated ->
                    viewModel.sendRecoveryOtp(onGenerated)
                },
                onVerifyAndReset = { otp, newPin, onSuccess, onError ->
                    viewModel.verifyRecoveryOtpAndResetPin(
                        otp = otp,
                        newPin = newPin,
                        onSuccess = {
                            Toast.makeText(context, context.getString(R.string.toast_pin_reset_success), Toast.LENGTH_LONG).show()
                            viewModel.showPinRecoveryDialog = false
                            onSuccess()
                        },
                        onFailed = { _ ->
                            onError(context.getString(R.string.recovery_err_invalid_otp))
                        }
                    )
                },
                onSaveEmail = { email ->
                    viewModel.setRecoveryEmail(email)
                }
            )
        }

        // 6. App Options Dialog (Open, Block/Unblock, Uninstall, Info)
        selectedAppForOptions?.let { app ->
            TvAppOptionsDialog(
                appName = app.appName,
                packageName = app.packageName,
                icon = app.icon,
                isBlocked = app.isBlocked,
                onDismiss = { selectedAppForOptions = null },
                onOpenApp = {
                    val targetApp = app
                    selectedAppForOptions = null
                    if (targetApp.isBlocked && !isBypassed) {
                        viewModel.pinPromptSuccessCallback = {
                            launchApp(context, targetApp, viewModel)
                        }
                        viewModel.showPinPromptForSettings = true
                    } else {
                        launchApp(context, targetApp, viewModel)
                    }
                },
                onToggleBlock = {
                    val targetApp = app
                    selectedAppForOptions = null
                    viewModel.pinPromptSuccessCallback = {
                        viewModel.toggleAppBlocked(targetApp.packageName, !targetApp.isBlocked)
                    }
                    viewModel.showPinPromptForSettings = true
                },
                onUninstallApp = {
                    val pkg = app.packageName
                    selectedAppForOptions = null
                    try {
                        val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                            data = Uri.parse("package:$pkg")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(uninstallIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, context.getString(R.string.toast_launch_failed, e.message ?: ""), Toast.LENGTH_SHORT).show()
                    }
                },
                onAppInfo = {
                    val pkg = app.packageName
                    selectedAppForOptions = null
                    try {
                        val infoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:$pkg")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(infoIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, context.getString(R.string.toast_launch_failed, e.message ?: ""), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

@Composable
fun ScreentimeStatusCard(
    settings: ParentalSettings,
    remainingMs: Long,
    isBypassed: Boolean,
    onExtendClicked: () -> Unit
) {
    var isPillFocused by remember { mutableStateOf(false) }

    val containerBg = if (isBypassed) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(containerBg)
            .border(
                width = if (isPillFocused) 2.dp else 1.dp,
                color = if (isPillFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(27.dp)
            )
            .onFocusChanged { isPillFocused = it.isFocused }
            .focusable()
            .clickable {
                if (settings.dailyLimitMinutes > 0 && !isBypassed) {
                    onExtendClicked()
                }
            }
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val icon = if (isBypassed) Icons.Default.SupervisorAccount else Icons.Default.Shield
        val color = if (isBypassed) MaterialTheme.colorScheme.primary else AccentGreen

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )

        Column {
            Text(
                text = if (isBypassed) stringResource(R.string.supervisor_mode) else stringResource(R.string.remaining_screentime),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
            )

            val text = when {
                isBypassed -> stringResource(R.string.unlimited_session)
                settings.dailyLimitMinutes == 0 -> stringResource(R.string.unlimited_play)
                else -> {
                    val remainingMins = (remainingMs / (60 * 1000L)).toInt()
                    val remainingSecs = ((remainingMs % (60 * 1000L)) / 1000L).toInt()
                    if (remainingMins > 0) stringResource(R.string.remaining_mins, remainingMins) else stringResource(R.string.remaining_secs, remainingSecs)
                }
            }

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        // If child screentime has a countdown limit, display a quick "+15" pill parents can click easily
        if (settings.dailyLimitMinutes > 0 && !isBypassed) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.plus_15m_short),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AccentOrange
                    )
                )
            }
        }
    }
}

private fun launchApp(
    context: Context,
    app: LauncherAppItem,
    viewModel: LauncherViewModel
) {
    try {
        val pm = context.packageManager
        val launchIntent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(app.packageName, app.activityName)
                addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        viewModel.logAppLaunch(app.packageName, app.appName)
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.toast_launch_failed, e.message ?: ""), Toast.LENGTH_SHORT).show()
    }
}

