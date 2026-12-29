package com.example.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

    val use24HourClock = (uiState as? LauncherUiState.Success)?.settings?.use24HourClock ?: false
    val timeFormatter = remember(use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "HH:mm" else "hh:mm a", Locale.getDefault())
    }
    val dateKeyFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var currentTime by remember { mutableStateOf(timeFormatter.format(Date())) }
    var currentDateKey by remember { mutableStateOf(dateKeyFormatter.format(Date())) }
    var currentMinutesOfDay by remember {
        val cal = Calendar.getInstance()
        mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var selectedAppForOptions by remember { mutableStateOf<LauncherAppItem?>(null) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var showChoreBonusDialog by remember { mutableStateOf(false) }
    var showProfileSwitcherDialog by remember { mutableStateOf(false) }
    var lastUserInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(use24HourClock) {
        while (true) {
            val now = Date()
            currentTime = timeFormatter.format(now)
            currentDateKey = dateKeyFormatter.format(now)
            val cal = Calendar.getInstance().apply { time = now }
            currentMinutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            delay(10000)
        }
    }

    val wallpaperPreset by viewModel.wallpaperPreset.collectAsState()
    val wallpaperResId = when (wallpaperPreset.uppercase(Locale.ROOT)) {
        "TWILIGHT" -> R.drawable.img_wallpaper_twilight
        "OCEAN_GLOW" -> R.drawable.img_wallpaper_ocean
        "FOREST_NIGHT" -> R.drawable.img_wallpaper_forest
        else -> null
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
        if (wallpaperResId != null) {
            val isLight = themeMode == "LIGHT"
            val previewPainter = if (LocalInspectionMode.current) painterResource(id = wallpaperResId) else null
            AsyncImage(
                model = wallpaperResId,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isLight) {
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.68f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.84f)
                                )
                            } else {
                                listOf(
                                    Color(0xFF07090F).copy(alpha = 0.62f),
                                    Color(0xFF07090F).copy(alpha = 0.44f),
                                    Color(0xFF07090F).copy(alpha = 0.74f)
                                )
                            }
                        )
                    )
            )
        }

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
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "launcherScreenTransition"
                ) { mode ->
                    when (mode) {
                        "ONBOARDING" -> {
                            OnboardingScreen(
                                initialThemeMode = settings.themeMode,
                                initialDailyLimitMinutes = settings.dailyLimitMinutes,
                                onPreviewThemeChange = { previewMode -> viewModel.setThemeMode(previewMode) },
                                onOpenDefaultHomeSettings = { viewModel.openDefaultLauncherSettings(context) },
                                onBackFromFirstStep = if (viewModel.showOnboardingOverride) {
                                    { viewModel.cancelReplayOnboarding() }
                                } else {
                                    null
                                },
                                onComplete = { chosenTheme, chosenLimit, chosenPin, chosenQuestion, chosenAnswer ->
                                    viewModel.completeOnboarding(
                                        themeMode = chosenTheme,
                                        dailyLimitMinutes = chosenLimit,
                                        customPin = chosenPin,
                                        securityQuestion = chosenQuestion,
                                        securityAnswer = chosenAnswer
                                    )
                                }
                            )
                        }
                        "LOCKED" -> {
                            val morningAlarmUnlockText = if (settings.use24HourClock) {
                                String.format(Locale.getDefault(), "%02d:%02d", settings.morningAlarmHour, settings.morningAlarmMinute)
                            } else {
                                val hr12 = if (settings.morningAlarmHour > 12) settings.morningAlarmHour - 12 else (if (settings.morningAlarmHour == 0) 12 else settings.morningAlarmHour)
                                stringResource(
                                    if (settings.morningAlarmHour >= 12) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                                    hr12,
                                    settings.morningAlarmMinute
                                )
                            }
                            val lockCustomMsg = when (state.lockReason) {
                                LockReason.MORNING_ALARM -> settings.morningAlarmCustomMessage
                                LockReason.BEDTIME -> settings.bedtimeCustomMessage
                                else -> ""
                            }
                            FullscreenLockOverlay(
                                reason = state.lockReason,
                                pauseRemainingMs = state.pauseRemainingMs,
                                customMessage = lockCustomMsg,
                                morningAlarmUnlockLabel = if (state.lockReason == LockReason.MORNING_ALARM) morningAlarmUnlockText else "",
                                onBypassClicked = {
                                    viewModel.pinPromptSuccessCallback = {
                                        if (state.lockReason == LockReason.PAUSED) {
                                            viewModel.resumeTv()
                                        } else {
                                            viewModel.bypassLockWithParentSession()
                                        }
                                    }
                                    viewModel.showPinPromptForSettings = true
                                }
                            )
                        }
                        "SETTINGS" -> {
                            ParentalSettingsScreen(
                                viewModel = viewModel,
                                onCloseSettings = { viewModel.lockParentSession() }
                            )
                        }
                        else -> {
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

                            LaunchedEffect(Unit) {
                                lastUserInteractionMs = System.currentTimeMillis()
                            }

                            // Auto-enter Ambient Idle Clock after configured inactivity window on HOME
                            LaunchedEffect(
                                settings.ambientClockEnabled,
                                settings.ambientIdleMinutes,
                                viewModel.isAmbientClockActive,
                                showPauseDialog,
                                showChoreBonusDialog,
                                showProfileSwitcherDialog,
                                selectedAppForOptions,
                                viewModel.showPinPromptForSettings,
                                viewModel.showPinRecoveryDialog
                            ) {
                                val anyModalOpen = showPauseDialog ||
                                    showChoreBonusDialog ||
                                    showProfileSwitcherDialog ||
                                    selectedAppForOptions != null ||
                                    viewModel.showPinPromptForSettings ||
                                    viewModel.showPinRecoveryDialog
                                if (settings.ambientClockEnabled && settings.ambientIdleMinutes > 0 && !viewModel.isAmbientClockActive && !anyModalOpen) {
                                    val idleThresholdMs = settings.ambientIdleMinutes * 60_000L
                                    while (!viewModel.isAmbientClockActive) {
                                        val elapsed = System.currentTimeMillis() - lastUserInteractionMs
                                        if (elapsed >= idleThresholdMs) {
                                            viewModel.isAmbientClockActive = true
                                            break
                                        }
                                        delay((idleThresholdMs - elapsed).coerceIn(5_000L, 15_000L))
                                    }
                                }
                            }

                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onPreviewKeyEvent {
                                        lastUserInteractionMs = System.currentTimeMillis()
                                        false
                                    }
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                awaitPointerEvent(PointerEventPass.Initial)
                                                lastUserInteractionMs = System.currentTimeMillis()
                                            }
                                        }
                                    }
                            ) {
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
                                    HomeTopStatusBar(
                                        settings = settings,
                                        kidProfiles = state.kidProfiles,
                                        isCompact = isCompact,
                                        isWideEnoughForClock = isWideEnoughForClock,
                                        isBypassed = isBypassed,
                                        themeMode = themeMode,
                                        currentTime = currentTime,
                                        onOpenProfileSwitcher = { showProfileSwitcherDialog = true },
                                        onOpenAmbientClock = { viewModel.isAmbientClockActive = true },
                                        onOpenChoreBonus = { showChoreBonusDialog = true },
                                        onOpenPauseDialog = { showPauseDialog = true },
                                        onToggleTheme = { viewModel.toggleThemeMode() },
                                        onOpenSettings = {
                                            viewModel.pinPromptSuccessCallback = {
                                                viewModel.bypassLockWithParentSession()
                                                viewModel.showParentalSettings = true
                                            }
                                            viewModel.showPinPromptForSettings = true
                                        }
                                    )

                                    val upcomingBedtime = viewModel.getUpcomingBedtimeWindow(settings)
                                    SupervisionStatusCard(
                                        settings = settings,
                                        upcomingBedtime = upcomingBedtime,
                                        totalLimitMinutes = state.effectiveDailyLimitMinutes,
                                        remainingMs = state.remainingScreentimeMs,
                                        isCompact = isCompact,
                                        isBypassed = isBypassed,
                                        onAskMoreTimeClicked = { showChoreBonusDialog = true }
                                    )

                                    DailyRoutineStrip(
                                        routine = state.dailyRoutine,
                                        onOpenChoreBonus = { showChoreBonusDialog = true }
                                    )

                                    val bedtimeStartTotalMins = upcomingBedtime.startHour * 60 + upcomingBedtime.startMinute
                                    val minutesUntilBedtime = if (bedtimeStartTotalMins >= currentMinutesOfDay) {
                                        bedtimeStartTotalMins - currentMinutesOfDay
                                    } else {
                                        (24 * 60 - currentMinutesOfDay) + bedtimeStartTotalMins
                                    }
                                    val isBedtimeNow = viewModel.isBedtimeActive(settings)
                                    val todayWarningKey = settings.lastActiveDate.ifBlank { currentDateKey }
                                    val warningWindowMins = if (settings.bedtimeWindDownEnabled) {
                                        settings.bedtimeWindDownMinutes.coerceIn(5, 60)
                                    } else {
                                        15
                                    }
                                    val showBedtimeWarning = settings.bedtimeEnabled &&
                                        !isBedtimeNow &&
                                        !isLocked &&
                                        !isBypassed &&
                                        minutesUntilBedtime in 1..warningWindowMins &&
                                        viewModel.bedtimeWarningDismissedForDay != todayWarningKey

                                    BedtimeWindDownBanner(
                                        visible = showBedtimeWarning,
                                        minutesUntilBedtime = minutesUntilBedtime,
                                        isDimmingEnabled = settings.bedtimeWindDownEnabled,
                                        onDismiss = { viewModel.dismissBedtimeWarning(todayWarningKey) }
                                    )

                                    RatingAndSharePromptBanners(
                                        showRatingSuggestion = viewModel.shouldShowRatingPrompt(settings),
                                        showShareSuggestion = viewModel.shouldShowSharePrompt(settings),
                                        onDismissRating = { permanent -> viewModel.dismissRatingPrompt(permanent) },
                                        onRateNow = { viewModel.rateApp(context) },
                                        onDismissShare = { permanent -> viewModel.dismissSharePrompt(permanent) },
                                        onShareNow = { viewModel.shareApp(context) }
                                    )

                                    HomeFilterAndSearchBar(
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        isSearchActive = isSearchActive,
                                        searchFocusRequester = searchFocusRequester,
                                        appSortOrder = settings.appSortOrder,
                                        homeLayoutMode = settings.homeLayoutMode,
                                        onToggleSearch = {
                                            if (isSearchActive && searchQuery.isEmpty()) {
                                                isSearchActive = false
                                            } else {
                                                isSearchActive = !isSearchActive
                                            }
                                        },
                                        onSearchQueryChange = { searchQuery = it },
                                        onClearOrCloseSearch = {
                                            if (searchQuery.isNotEmpty()) {
                                                searchQuery = ""
                                            } else {
                                                isSearchActive = false
                                            }
                                        },
                                        onSelectCategory = { cat -> viewModel.selectCategory(cat) },
                                        onToggleLayoutMode = { viewModel.toggleHomeLayoutMode(settings.homeLayoutMode) },
                                        onToggleSortOrder = {
                                            val nextOrder = if (settings.appSortOrder.equals("MOST_USED", ignoreCase = true)) "AZ" else "MOST_USED"
                                            viewModel.setAppSortOrder(nextOrder)
                                        }
                                    )

                                    HomeworkModeBanner(
                                        visible = settings.isHomeworkMode,
                                        onTurnOffClicked = {
                                            if (isBypassed) {
                                                viewModel.setHomeworkMode(false)
                                            } else {
                                                viewModel.pinPromptSuccessCallback = { viewModel.setHomeworkMode(false) }
                                                viewModel.showPinPromptForSettings = true
                                            }
                                        }
                                    )

                                    val isMostUsedOrder = settings.appSortOrder.equals("MOST_USED", ignoreCase = true)
                                    val appComparator = remember(isMostUsedOrder) {
                                        if (isMostUsedOrder) {
                                            compareByDescending<LauncherAppItem> { it.launchCount }
                                                .thenBy { it.appName.lowercase(Locale.ROOT) }
                                        } else {
                                            compareBy<LauncherAppItem> { it.appName.lowercase(Locale.ROOT) }
                                        }
                                    }
                                    val visibleApps = (if (isBypassed) {
                                        state.apps
                                    } else {
                                        state.apps.filter { !it.isBlocked }
                                    }).filter { app ->
                                        val matchesHomework = !settings.isHomeworkMode || isBypassed ||
                                            app.category.equals("Educational", ignoreCase = true)
                                        matchesHomework &&
                                            app.appName.contains(searchQuery, ignoreCase = true) &&
                                            (selectedCategory == "All" || app.category.equals(selectedCategory, ignoreCase = true))
                                    }.sortedWith(appComparator)

                                    val showPinnedSplit = searchQuery.isBlank() && selectedCategory == "All" && visibleApps.any { it.isPinned }
                                    val pinnedApps = if (showPinnedSplit) visibleApps.filter { it.isPinned } else emptyList()
                                    val remainingApps = if (showPinnedSplit) {
                                        visibleApps.filter { !it.isPinned }
                                    } else {
                                        visibleApps.sortedWith(compareByDescending<LauncherAppItem> { it.isPinned }.then(appComparator))
                                    }

                                    HomeSectionHeaderRow(
                                        showPinnedSplit = showPinnedSplit,
                                        isBypassed = isBypassed,
                                        parentAutoLockRemainingMs = state.parentAutoLockRemainingMs,
                                        onLockParentSession = { viewModel.lockParentSession() }
                                    )

                                    val handleAppLaunch: (LauncherAppItem) -> Unit = { app ->
                                        viewModel.touchParentSessionActivity()
                                        if ((app.isBlocked || app.isDailyLimitReached) && !isBypassed) {
                                            if (app.isDailyLimitReached && !app.isBlocked) {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.toast_app_limit_reached, app.appName),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            viewModel.pinPromptSuccessCallback = { launchApp(context, app, viewModel) }
                                            viewModel.showPinPromptForSettings = true
                                        } else {
                                            launchApp(context, app, viewModel)
                                        }
                                    }

                                    val useCategoryRows = !settings.homeLayoutMode.equals("GRID", ignoreCase = true) &&
                                        selectedCategory == "All" &&
                                        searchQuery.isBlank()

                                    when {
                                        visibleApps.isEmpty() -> {
                                            HomeEmptyAppsState(
                                                hasActiveFilter = searchQuery.isNotEmpty() || selectedCategory != "All",
                                                onResetFilters = {
                                                    searchQuery = ""
                                                    isSearchActive = false
                                                    viewModel.selectCategory("All")
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        useCategoryRows -> {
                                            HomeCategoryRowsView(
                                                visibleApps = visibleApps,
                                                recentlyUsedApps = state.recentlyUsedApps,
                                                pinnedApps = pinnedApps,
                                                isCompact = isCompact,
                                                gridDensity = settings.gridDensity,
                                                isBypassed = isBypassed,
                                                onLaunchApp = handleAppLaunch,
                                                onLongPressApp = { selectedAppForOptions = it },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        else -> {
                                            HomeClassicGridView(
                                                recentlyUsedApps = state.recentlyUsedApps,
                                                showRecentlyUsedStrip = selectedCategory == "All" && searchQuery.isBlank(),
                                                showPinnedSplit = showPinnedSplit,
                                                pinnedApps = pinnedApps,
                                                remainingApps = remainingApps,
                                                isCompact = isCompact,
                                                gridDensity = settings.gridDensity,
                                                isBypassed = isBypassed,
                                                onLaunchApp = handleAppLaunch,
                                                onLongPressApp = { selectedAppForOptions = it },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Non-blocking gradual warm amber bedtime wind-down dimming scrim
                                val animatedWindDownAlpha by animateFloatAsState(
                                    targetValue = state.windDownDimAlpha.coerceIn(0f, 0.45f),
                                    animationSpec = tween(durationMillis = 900),
                                    label = "windDownDimAlpha"
                                )
                                if (animatedWindDownAlpha > 0.005f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF2B1404).copy(alpha = animatedWindDownAlpha))
                                            .testTag("wind_down_dim_overlay")
                                    )
                                }

                                // Calm Living-Room Ambient Idle Clock Overlay
                                if (viewModel.isAmbientClockActive && settings.ambientClockEnabled) {
                                    val activeProf = state.kidProfiles.firstOrNull { it.id == settings.activeProfileId }
                                        ?: state.kidProfiles.firstOrNull { it.isActive }
                                    val bedtimeWindow = viewModel.getUpcomingBedtimeWindow(settings)
                                    val bedtimeChipText = if (settings.bedtimeEnabled) {
                                        val formatted = if (settings.use24HourClock) {
                                            String.format(Locale.getDefault(), "%02d:%02d", bedtimeWindow.startHour, bedtimeWindow.startMinute)
                                        } else {
                                            val hr12 = if (bedtimeWindow.startHour > 12) bedtimeWindow.startHour - 12 else if (bedtimeWindow.startHour == 0) 12 else bedtimeWindow.startHour
                                            stringResource(
                                                if (bedtimeWindow.startHour >= 12) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                                                hr12,
                                                bedtimeWindow.startMinute
                                            )
                                        }
                                        stringResource(R.string.profiles_bedtime_summary, formatted)
                                    } else {
                                        null
                                    }
                                    val resolvedNote = resolveScheduledAmbientMessage(settings)
                                    val noteHeaderRes = when (resolvedNote.slot) {
                                        AmbientNoteSlot.MORNING -> R.string.ambient_morning_note_header
                                        AmbientNoteSlot.AFTERNOON -> R.string.ambient_afternoon_note_header
                                        AmbientNoteSlot.EVENING -> R.string.ambient_evening_note_header
                                        AmbientNoteSlot.DEFAULT -> R.string.ambient_family_note_header
                                    }
                                    val nightDimActive = isAmbientNightDimActive(
                                        settings = settings,
                                        isBedtimeNow = viewModel.isBedtimeActive(settings)
                                    )
                                    HomeAmbientClockScreen(
                                        currentTime = currentTime,
                                        profileName = settings.profileName.ifBlank { stringResource(R.string.default_profile_name) },
                                        avatarColorKey = activeProf?.avatarColorKey ?: settings.accentTheme,
                                        familyMessage = resolvedNote.message,
                                        messageHeader = stringResource(noteHeaderRes),
                                        bedtimeLabel = bedtimeChipText,
                                        dailyRoutine = state.dailyRoutine,
                                        burnInDriftEnabled = settings.ambientBurnInDriftEnabled,
                                        isNightDimActive = nightDimActive,
                                        onWake = {
                                            lastUserInteractionMs = System.currentTimeMillis()
                                            viewModel.isAmbientClockActive = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Secure 4-digit PIN pad prompt overlay
        if (viewModel.showPinPromptForSettings) {
            TvPinPadDialog(
                title = stringResource(R.string.pin_dialog_title_auth),
                errorText = stringResource(R.string.toast_invalid_pin),
                errorTrigger = viewModel.pinErrorTrigger,
                lockoutUntilMs = viewModel.pinLockoutUntilMs,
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
                            val lockoutSecs = viewModel.getPinLockoutRemainingSeconds()
                            val msg = if (lockoutSecs > 0) {
                                context.getString(R.string.pin_lockout_message, lockoutSecs)
                            } else {
                                context.getString(R.string.toast_invalid_pin)
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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

        // TV PIN Recovery Dialog via Parent Security Question
        if (viewModel.showPinRecoveryDialog) {
            val currentSettings = (uiState as? LauncherUiState.Success)?.settings
            val securityQuestion = currentSettings?.securityQuestion ?: ""
            val hasSecurityQuestion = securityQuestion.isNotBlank() &&
                !(currentSettings?.securityAnswerHash.isNullOrBlank())
            TvPinRecoveryDialog(
                securityQuestion = securityQuestion,
                hasSecurityQuestionConfigured = hasSecurityQuestion,
                onDismiss = { viewModel.showPinRecoveryDialog = false },
                onVerifyAnswer = { answer, onResult -> viewModel.verifySecurityAnswer(answer, onResult) },
                onResetPin = { answer, newPin, onSuccess, onError ->
                    viewModel.verifySecurityAnswerAndResetPin(
                        answer = answer,
                        newPin = newPin,
                        onSuccess = {
                            Toast.makeText(context, context.getString(R.string.toast_pin_reset_success), Toast.LENGTH_LONG).show()
                            viewModel.showPinRecoveryDialog = false
                            onSuccess()
                        },
                        onFailed = { onError(context.getString(R.string.security_q_reset_failed)) }
                    )
                }
            )
        }

        // App Options Dialog
        selectedAppForOptions?.let { app ->
            fun requireParentAuthOrRun(action: () -> Unit) {
                if (isBypassed) {
                    viewModel.touchParentSessionActivity()
                    action()
                } else {
                    viewModel.pinPromptSuccessCallback = action
                    viewModel.showPinPromptForSettings = true
                }
            }

            TvAppOptionsDialog(
                appName = app.appName,
                packageName = app.packageName,
                icon = app.icon,
                isBlocked = app.isBlocked,
                isPinned = app.isPinned,
                onDismiss = { selectedAppForOptions = null },
                onOpenApp = {
                    val targetApp = app
                    selectedAppForOptions = null
                    if ((targetApp.isBlocked || targetApp.isDailyLimitReached) && !isBypassed) {
                        if (targetApp.isDailyLimitReached && !targetApp.isBlocked) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.toast_app_limit_reached, targetApp.appName),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        requireParentAuthOrRun { launchApp(context, targetApp, viewModel) }
                    } else {
                        viewModel.touchParentSessionActivity()
                        launchApp(context, targetApp, viewModel)
                    }
                },
                onTogglePin = {
                    val targetApp = app
                    selectedAppForOptions = null
                    requireParentAuthOrRun { viewModel.toggleAppPinned(targetApp.packageName, !targetApp.isPinned) }
                },
                onToggleBlock = {
                    val targetApp = app
                    selectedAppForOptions = null
                    requireParentAuthOrRun { viewModel.toggleAppBlocked(targetApp.packageName, !targetApp.isBlocked) }
                },
                onUninstallApp = {
                    val pkg = app.packageName
                    selectedAppForOptions = null
                    requireParentAuthOrRun {
                        try {
                            val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                                data = Uri.parse("package:$pkg")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(uninstallIntent)
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.toast_launch_failed, e.message ?: ""), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onAppInfo = {
                    val pkg = app.packageName
                    selectedAppForOptions = null
                    requireParentAuthOrRun {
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
                }
            )
        }

        // Timed Break & Homework Mode Quick Dialog
        if (showPauseDialog) {
            val currentHomeworkMode = (uiState as? LauncherUiState.Success)?.settings?.isHomeworkMode ?: false
            PauseAndFocusDialog(
                isHomeworkMode = currentHomeworkMode,
                onDismiss = { showPauseDialog = false },
                onSelectBreakDuration = { minutes ->
                    showPauseDialog = false
                    viewModel.pauseTvNow(minutes)
                },
                onToggleHomeworkMode = { enable ->
                    showPauseDialog = false
                    if (!enable && !isBypassed) {
                        viewModel.pinPromptSuccessCallback = { viewModel.setHomeworkMode(false) }
                        viewModel.showPinPromptForSettings = true
                    } else {
                        viewModel.setHomeworkMode(enable)
                    }
                }
            )
        }

        // Chore & Reading Bonus Time Dialog (PIN-verified in Kid Mode)
        if (showChoreBonusDialog) {
            val successState = uiState as? LauncherUiState.Success
            val activeId = successState?.settings?.activeProfileId ?: 0
            val currentChores = filterChoresForProfile(successState?.choreRewards ?: emptyList(), activeId)
            ChoreBonusDialog(
                chores = currentChores,
                todayDateKey = currentDateKey,
                onDismiss = { showChoreBonusDialog = false },
                onSelectChore = { chore ->
                    showChoreBonusDialog = false
                    val runAward = {
                        viewModel.awardChoreReward(chore)
                        Toast.makeText(
                            context,
                            context.getString(R.string.chore_bonus_toast_awarded, chore.bonusMinutes, chore.title),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    if (isBypassed) {
                        viewModel.touchParentSessionActivity()
                        runAward()
                    } else {
                        viewModel.pinPromptSuccessCallback = runAward
                        viewModel.showPinPromptForSettings = true
                    }
                },
                onQuickPlus15m = {
                    showChoreBonusDialog = false
                    val runQuick = {
                        viewModel.grantBonusScreentime(15)
                        Toast.makeText(context, context.getString(R.string.toast_added_screentime), Toast.LENGTH_SHORT).show()
                    }
                    if (isBypassed) {
                        viewModel.touchParentSessionActivity()
                        runQuick()
                    } else {
                        viewModel.pinPromptSuccessCallback = runQuick
                        viewModel.showPinPromptForSettings = true
                    }
                }
            )
        }

        // Multi-Child Profile Switcher Dialog (PIN-verified when switching to a different child in Kid Mode)
        if (showProfileSwitcherDialog) {
            val successState = uiState as? LauncherUiState.Success
            val profiles = successState?.kidProfiles ?: emptyList()
            val activeId = successState?.settings?.activeProfileId ?: 0
            KidProfileSwitcherDialog(
                profiles = profiles,
                activeProfileId = activeId,
                use24HourClock = use24HourClock,
                onDismiss = { showProfileSwitcherDialog = false },
                onSelectProfile = { chosen ->
                    showProfileSwitcherDialog = false
                    if (chosen.id == activeId) return@KidProfileSwitcherDialog
                    val runSwitch = {
                        viewModel.switchKidProfile(chosen.id)
                        Toast.makeText(
                            context,
                            context.getString(R.string.profiles_switched_toast, chosen.name),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    if (isBypassed) {
                        viewModel.touchParentSessionActivity()
                        runSwitch()
                    } else {
                        viewModel.pinPromptSuccessCallback = runSwitch
                        viewModel.showPinPromptForSettings = true
                    }
                }
            )
        }
    }
}
