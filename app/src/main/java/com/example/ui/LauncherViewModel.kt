package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppDetail
import com.example.data.AppRestriction
import com.example.data.ChoreReward
import com.example.data.DailyUsageRecord
import com.example.data.KidProfile
import com.example.data.LaunchLog
import com.example.data.LauncherRepository
import com.example.data.ParentalSettings
import com.example.data.UsageReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface LauncherUiState {
    object Loading : LauncherUiState
    data class Success(
        val apps: List<LauncherAppItem>,
        val settings: ParentalSettings,
        val restrictions: List<AppRestriction>,
        val recentLogs: List<LaunchLog>,
        val isLocked: Boolean,
        val lockReason: LockReason,
        val remainingScreentimeMs: Long,
        val parentAutoLockRemainingMs: Long = -1L,
        val weeklyUsage: List<DailyUsageRecord> = emptyList(),
        val effectiveDailyLimitMinutes: Int = 60,
        val pauseRemainingMs: Long = -1L,
        val choreRewards: List<ChoreReward> = emptyList(),
        val windDownMinutesRemaining: Int = -1,
        val windDownDimAlpha: Float = 0f,
        val recentlyUsedApps: List<LauncherAppItem> = emptyList(),
        val kidProfiles: List<KidProfile> = emptyList(),
        val dailyRoutine: DailyRoutineSummary = DailyRoutineSummary()
    ) : LauncherUiState
}

class LauncherViewModel(
    private val repository: LauncherRepository
) : ViewModel() {

    companion object {
        const val MAX_PIN_ATTEMPTS_BEFORE_LOCKOUT = 3
        const val BASE_PIN_LOCKOUT_MS = 30_000L
        const val ESCALATED_PIN_LOCKOUT_MS = 60_000L
    }

    private val _uiState = MutableStateFlow<LauncherUiState>(LauncherUiState.Loading)
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    // Temporary parent override state (e.g., bypass screen lock for parents' session)
    private val _isParentBypassed = MutableStateFlow(false)
    val isParentBypassed: StateFlow<Boolean> = _isParentBypassed.asStateFlow()

    // Last parent activity timestamp for automatic re-lock back to Kid Mode
    private val _parentSessionLastActivityMs = MutableStateFlow(0L)

    // Cached installed apps loaded off the main thread (eliminates polling PackageManager every tick)
    private val _installedApps = MutableStateFlow<List<AppDetail>>(emptyList())

    // Periodic clock tick so bedtime lock and auto-lock countdowns update accurately
    private val _clockTick = MutableStateFlow(0L)

    // Current category filter on main screen
    var selectedCategory by mutableStateOf("All")

    fun selectCategory(cat: String) {
        selectedCategory = cat
    }

    // Theme mode, accent color theme, and ambient wallpaper preset flows
    private val _themeMode = MutableStateFlow("DARK")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _accentTheme = MutableStateFlow("INDIGO")
    val accentTheme: StateFlow<String> = _accentTheme.asStateFlow()

    private val _wallpaperPreset = MutableStateFlow("MINIMAL")
    val wallpaperPreset: StateFlow<String> = _wallpaperPreset.asStateFlow()

    // In-memory active launched app session for accurate foreground per-app usage tracking
    private var activeLaunchedPackage: String? = null
    private var activeLaunchedAtMs: Long = 0L

    // Screen navigation overlay states (not Room managed to avoid DB roundtrips)
    var showParentalSettings by mutableStateOf(false)
    var showOnboardingOverride by mutableStateOf(false)
    var isAmbientClockActive by mutableStateOf(false)
    var showPinPromptForSettings by mutableStateOf(false)
    var showPinRecoveryDialog by mutableStateOf(false)
    var pinPromptSuccessCallback: (() -> Unit)? by mutableStateOf(null)
    var pinErrorTrigger by mutableIntStateOf(0)
    var failedPinAttempts by mutableIntStateOf(0)
    var pinLockoutUntilMs by mutableLongStateOf(0L)
    private var pinLockoutBatchCount = 0
    var bedtimeWarningDismissedForDay by mutableStateOf("")

    private var trackingJob: Job? = null

    init {
        viewModelScope.launch {
            // Initial sync of installed apps on IO thread, seed default profile, and increment launch count
            repository.syncInstalledApps()
            repository.ensureDefaultKidProfile()
            _installedApps.value = repository.getInstalledAppDetails()
            repository.incrementAppLaunchCount()

            // Combine data flows reactively without touching PackageManager on every DB tick
            combine(
                repository.settingsFlow,
                repository.restrictionsFlow,
                repository.recentLogsFlow,
                repository.last7DaysUsageFlow,
                repository.choreRewardsFlow,
                repository.kidProfilesFlow,
                _installedApps,
                _isParentBypassed,
                _clockTick
            ) { values ->
                val settingsOpt = values[0] as ParentalSettings?
                @Suppress("UNCHECKED_CAST")
                val restrictions = values[1] as List<AppRestriction>
                @Suppress("UNCHECKED_CAST")
                val logs = values[2] as List<LaunchLog>
                @Suppress("UNCHECKED_CAST")
                val weeklyUsage = values[3] as List<DailyUsageRecord>
                @Suppress("UNCHECKED_CAST")
                val choreRewards = values[4] as List<ChoreReward>
                @Suppress("UNCHECKED_CAST")
                val kidProfiles = values[5] as List<KidProfile>
                @Suppress("UNCHECKED_CAST")
                val fullApps = values[6] as List<AppDetail>
                val bypassed = values[7] as Boolean

                val settings = settingsOpt ?: repository.getSettings()
                _themeMode.value = settings.themeMode
                _accentTheme.value = settings.accentTheme
                _wallpaperPreset.value = settings.wallpaperPreset

                val todayStr = repository.getCurrentDateString()
                val restrictionMap = restrictions.associateBy { it.packageName }
                val mappedApps = fullApps.map { detail ->
                    val restriction = restrictionMap[detail.packageName]
                    val appUsageToday = if (restriction != null && restriction.lastUsageDate == todayStr) {
                        restriction.usageTodayMs
                    } else {
                        0L
                    }
                    LauncherAppItem(
                        packageName = detail.packageName,
                        appName = detail.appName,
                        icon = detail.icon,
                        activityName = detail.activityName,
                        isBlocked = restriction?.isBlocked ?: false,
                        category = restriction?.category ?: repository.autoDetectCategory(detail.packageName, detail.appName),
                        isPinned = restriction?.isPinned ?: false,
                        launchCount = restriction?.launchCount ?: 0,
                        dailyLimitMinutes = restriction?.dailyLimitMinutes ?: 0,
                        usageTodayMs = appUsageToday
                    )
                }

                // Check Pause TV, Bedtime, and Screentime constraints (never lock during first-time onboarding)
                val nowMs = System.currentTimeMillis()
                val nowCal = Calendar.getInstance()
                val onboardingPending = !settings.hasCompletedOnboarding || showOnboardingOverride
                val effectiveLimitMinutes = getEffectiveDailyLimitMinutes(settings, nowCal)
                val pausedActive = !onboardingPending && !bypassed && isPauseActive(settings, nowMs)
                val pauseRemainingMs = if (pausedActive) getPauseRemainingMs(settings, nowMs) else -1L
                val bedtimeActive = !onboardingPending && !bypassed && isBedtimeActive(settings, nowCal)
                val morningAlarmActive = !onboardingPending && !bypassed && isMorningAlarmLockActive(settings, nowCal)
                val totalLimitMs = effectiveLimitMinutes * 60 * 1000L
                val screentimeExhausted = !onboardingPending && !bypassed && effectiveLimitMinutes > 0 && settings.usageTodayMs >= totalLimitMs

                val (isLocked, lockReason) = when {
                    pausedActive -> true to LockReason.PAUSED
                    bedtimeActive -> true to LockReason.BEDTIME
                    morningAlarmActive -> true to LockReason.MORNING_ALARM
                    screentimeExhausted -> true to LockReason.SCREENTIME
                    else -> false to LockReason.NONE
                }

                val windDown = if (onboardingPending) {
                    WindDownState(isActive = false, minutesRemaining = -1, dimAlpha = 0f)
                } else {
                    computeWindDownState(
                        settings = settings,
                        upcomingWindow = getUpcomingBedtimeWindow(settings, nowCal),
                        isBedtimeNow = bedtimeActive,
                        isLocked = isLocked,
                        isBypassed = bypassed,
                        calendar = nowCal
                    )
                }

                val recentlyUsed = if (settings.showRecentlyUsedRow) {
                    computeRecentlyUsedApps(
                        apps = mappedApps,
                        logs = logs,
                        isBypassed = bypassed,
                        isHomeworkMode = settings.isHomeworkMode
                    )
                } else {
                    emptyList()
                }

                val remainingMs = if (effectiveLimitMinutes > 0) {
                    (totalLimitMs - settings.usageTodayMs).coerceAtLeast(0L)
                } else {
                    -1L // Unlimited
                }

                val autoLockRemainingMs = if (bypassed && settings.parentAutoLockMinutes > 0 && _parentSessionLastActivityMs.value > 0L) {
                    val timeoutMs = settings.parentAutoLockMinutes * 60_000L
                    (timeoutMs - (System.currentTimeMillis() - _parentSessionLastActivityMs.value)).coerceAtLeast(0L)
                } else {
                    -1L
                }

                val activeProfileChores = filterChoresForProfile(choreRewards, settings.activeProfileId)
                val dailyRoutine = computeDailyRoutineSummary(
                    chores = activeProfileChores,
                    todayDateKey = todayStr,
                    weeklyUsage = weeklyUsage,
                    dailyLimitMinutes = effectiveLimitMinutes,
                    todayUsageMs = settings.usageTodayMs,
                    calendar = nowCal
                )

                LauncherUiState.Success(
                    apps = mappedApps,
                    settings = settings,
                    restrictions = restrictions,
                    recentLogs = logs,
                    isLocked = isLocked,
                    lockReason = lockReason,
                    remainingScreentimeMs = remainingMs,
                    parentAutoLockRemainingMs = autoLockRemainingMs,
                    weeklyUsage = weeklyUsage,
                    effectiveDailyLimitMinutes = effectiveLimitMinutes,
                    pauseRemainingMs = pauseRemainingMs,
                    choreRewards = choreRewards,
                    windDownMinutesRemaining = windDown.minutesRemaining,
                    windDownDimAlpha = windDown.dimAlpha,
                    recentlyUsedApps = recentlyUsed,
                    kidProfiles = kidProfiles,
                    dailyRoutine = dailyRoutine
                )
            }.collect { state ->
                _uiState.value = state
            }
        }

        // Start active tracking of screen time
        startScreentimeTracking()
    }

    private fun startScreentimeTracking() {
        trackingJob?.cancel()
        trackingJob = viewModelScope.launch {
            while (isActive) {
                delay(5000) // Update every 5 seconds — accurate and lightweight for TV devices
                val state = _uiState.value
                val isBypassed = _isParentBypassed.value
                // Auto-lock Parent Mode after configured inactivity window
                if (state is LauncherUiState.Success && isBypassed && state.settings.parentAutoLockMinutes > 0) {
                    val lastActivity = _parentSessionLastActivityMs.value
                    val timeoutMs = state.settings.parentAutoLockMinutes * 60_000L
                    if (lastActivity > 0L && (System.currentTimeMillis() - lastActivity) >= timeoutMs) {
                        lockParentSession()
                    }
                }

                // Auto-resume timed TV breaks when their scheduled end time arrives
                repository.clearExpiredPauseIfNeeded()

                val isStillBypassed = _isParentBypassed.value
                // Only count active screentime when onboarding is complete, in kid session, NOT locked, NOT inside settings, and NOT on ambient clock
                val shouldCount = state is LauncherUiState.Success &&
                    state.settings.hasCompletedOnboarding &&
                    !showOnboardingOverride &&
                    !isStillBypassed &&
                    !state.isLocked &&
                    !showParentalSettings &&
                    !isAmbientClockActive
                repository.updateScreentimeTracking(isActive = shouldCount)
                _clockTick.value = System.currentTimeMillis()
            }
        }
    }

    fun getPinLockoutRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (pinLockoutUntilMs <= nowMs) return 0
        return ((pinLockoutUntilMs - nowMs + 999L) / 1000L).toInt().coerceAtLeast(0)
    }

    fun verifyPin(enteredPin: String, onCorrect: () -> Unit, onIncorrect: () -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (now < pinLockoutUntilMs) {
                onIncorrect()
                return@launch
            }
            val settings = repository.getSettings()
            if (enteredPin == settings.pin) {
                failedPinAttempts = 0
                pinLockoutUntilMs = 0L
                pinLockoutBatchCount = 0
                onCorrect()
            } else {
                failedPinAttempts += 1
                if (failedPinAttempts >= MAX_PIN_ATTEMPTS_BEFORE_LOCKOUT) {
                    pinLockoutBatchCount += 1
                    val lockoutMs = if (pinLockoutBatchCount >= 2) ESCALATED_PIN_LOCKOUT_MS else BASE_PIN_LOCKOUT_MS
                    pinLockoutUntilMs = now + lockoutMs
                    failedPinAttempts = 0
                }
                onIncorrect()
            }
        }
    }

    fun setParentPin(newPin: String) {
        viewModelScope.launch {
            repository.setPin(newPin)
            failedPinAttempts = 0
            pinLockoutUntilMs = 0L
            pinLockoutBatchCount = 0
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            _themeMode.value = mode
            repository.setThemeMode(mode)
        }
    }

    fun toggleThemeMode() {
        val nextMode = if (_themeMode.value == "DARK") "LIGHT" else "DARK"
        setThemeMode(nextMode)
    }

    fun setAccentTheme(accentTheme: String) {
        viewModelScope.launch {
            _accentTheme.value = accentTheme
            repository.setAccentTheme(accentTheme)
        }
    }

    fun setWallpaperPreset(preset: String) {
        viewModelScope.launch {
            _wallpaperPreset.value = preset
            repository.setWallpaperPreset(preset)
        }
    }

    fun pauseTvNow(durationMinutes: Int = 0) {
        viewModelScope.launch {
            _isParentBypassed.value = false
            _parentSessionLastActivityMs.value = 0L
            showParentalSettings = false
            isAmbientClockActive = false
            repository.setTvPaused(true, durationMinutes)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun resumeTv() {
        viewModelScope.launch {
            repository.setTvPaused(false)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setHomeworkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHomeworkMode(enabled)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setAppDailyLimit(packageName: String, minutes: Int) {
        viewModelScope.launch {
            repository.updateAppDailyLimit(packageName, minutes)
        }
    }

    fun resetAppTodayUsage(packageName: String) {
        viewModelScope.launch {
            repository.resetAppTodayUsage(packageName)
        }
    }

    fun onReturnedToLauncher() {
        val pkg = activeLaunchedPackage ?: return
        val startedAt = activeLaunchedAtMs
        activeLaunchedPackage = null
        activeLaunchedAtMs = 0L
        val elapsedMs = System.currentTimeMillis() - startedAt
        if (elapsedMs > 2_000L) {
            viewModelScope.launch {
                repository.addAppUsage(pkg, elapsedMs)
            }
        }
    }

    fun exportBackupToUri(
        context: android.content.Context,
        uri: android.net.Uri,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val ok = try {
                val json = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: return@withContext false
                    true
                }
            } catch (_: Exception) {
                false
            }
            onResult(ok)
        }
    }

    fun importBackupFromUri(
        context: android.content.Context,
        uri: android.net.Uri,
        onResult: (Result<Int>) -> Unit
    ) {
        viewModelScope.launch {
            val result = try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Unable to read backup file")
                }
                repository.importBackupJson(json)
            } catch (e: Exception) {
                Result.failure(e)
            }
            if (result.isSuccess) {
                _clockTick.value = System.currentTimeMillis()
            }
            onResult(result)
        }
    }

    fun setSecurityQuestion(question: String, answer: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.setSecurityQuestion(question, answer)
            onResult(saved)
        }
    }

    fun verifySecurityAnswer(answer: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repository.verifySecurityAnswer(answer))
        }
    }

    fun verifySecurityAnswerAndResetPin(
        answer: String,
        newPin: String,
        onSuccess: () -> Unit,
        onFailed: () -> Unit
    ) {
        viewModelScope.launch {
            val success = repository.verifySecurityAnswerAndResetPin(answer, newPin)
            if (success) {
                failedPinAttempts = 0
                pinLockoutUntilMs = 0L
                pinLockoutBatchCount = 0
                onSuccess()
            } else {
                onFailed()
            }
        }
    }

    fun setParentAutoLockMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setParentAutoLockMinutes(minutes)
            if (_isParentBypassed.value) {
                _parentSessionLastActivityMs.value = System.currentTimeMillis()
            }
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun updateAppCategory(packageName: String, category: String) {
        viewModelScope.launch {
            repository.updateAppCategory(packageName, category)
        }
    }

    fun setCategoryBlocked(category: String, isBlocked: Boolean) {
        viewModelScope.launch {
            repository.setCategoryBlocked(category, isBlocked)
        }
    }

    fun setDailyLimit(minutes: Int) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            repository.updateSettings(settings.copy(dailyLimitMinutes = minutes))
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setWeekendDailyLimitEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWeekendDailyLimitEnabled(enabled)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setWeekendDailyLimitMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setWeekendDailyLimitMinutes(minutes)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setGridDensity(density: String) {
        viewModelScope.launch {
            repository.setGridDensity(density)
        }
    }

    fun setAppSortOrder(sortOrder: String) {
        viewModelScope.launch {
            repository.setAppSortOrder(sortOrder)
        }
    }

    fun setUse24HourClock(use24Hour: Boolean) {
        viewModelScope.launch {
            repository.setUse24HourClock(use24Hour)
        }
    }

    fun getEffectiveDailyLimitMinutes(
        settings: ParentalSettings,
        calendar: Calendar = Calendar.getInstance()
    ): Int {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
        return if (settings.weekendDailyLimitEnabled && isWeekend) {
            settings.weekendDailyLimitMinutes
        } else {
            settings.dailyLimitMinutes
        }
    }

    fun isWeekendToday(calendar: Calendar = Calendar.getInstance()): Boolean {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    }

    fun setBedtimeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBedtimeEnabled(enabled)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setBedtimeSchedule(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            repository.updateSettings(settings.copy(
                bedtimeStartHour = startHour,
                bedtimeEndHour = endHour
            ))
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setWeekendBedtimeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWeekendBedtimeEnabled(enabled)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setWeekendBedtimeSchedule(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            repository.setWeekendBedtimeSchedule(startHour, endHour)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun toggleAppBlocked(packageName: String, isBlocked: Boolean) {
        viewModelScope.launch {
            repository.updateAppBlockedStatus(packageName, isBlocked)
        }
    }

    fun toggleAppPinned(packageName: String, isPinned: Boolean) {
        viewModelScope.launch {
            repository.updateAppPinnedStatus(packageName, isPinned)
        }
    }

    fun logAppLaunch(packageName: String, appName: String) {
        if (!_isParentBypassed.value) {
            activeLaunchedPackage = packageName
            activeLaunchedAtMs = System.currentTimeMillis()
        }
        viewModelScope.launch {
            repository.logAppLaunch(packageName, appName)
        }
    }

    fun grantBonusScreentime(minutes: Int) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val effectiveLimit = getEffectiveDailyLimitMinutes(settings)
            repository.addBonusScreentime(minutes, effectiveLimit)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun bypassLockWithParentSession() {
        _parentSessionLastActivityMs.value = System.currentTimeMillis()
        _isParentBypassed.value = true
        _clockTick.value = System.currentTimeMillis()
    }

    fun touchParentSessionActivity() {
        if (_isParentBypassed.value) {
            _parentSessionLastActivityMs.value = System.currentTimeMillis()
        }
    }

    fun lockParentSession() {
        _isParentBypassed.value = false
        _parentSessionLastActivityMs.value = 0L
        showParentalSettings = false
        isAmbientClockActive = false
        _clockTick.value = System.currentTimeMillis()
    }

    fun refreshApps() {
        viewModelScope.launch {
            repository.syncInstalledApps()
            _installedApps.value = repository.getInstalledAppDetails()
        }
    }

    fun setProfileName(name: String) {
        viewModelScope.launch {
            repository.setProfileName(name)
        }
    }

    fun clearLaunchLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun deleteLaunchLog(logId: Int) {
        viewModelScope.launch {
            repository.deleteLog(logId)
        }
    }

    fun resetTodayUsage() {
        viewModelScope.launch {
            repository.resetTodayUsage()
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun deleteAppRestriction(packageName: String) {
        viewModelScope.launch {
            repository.deleteAppRestriction(packageName)
            _installedApps.value = repository.getInstalledAppDetails()
        }
    }

    private fun bedtimeWindowForNight(settings: ParentalSettings, dayOfWeek: Int): BedtimeWindow {
        val isWeekendNight = settings.weekendBedtimeEnabled &&
            (dayOfWeek == Calendar.FRIDAY || dayOfWeek == Calendar.SATURDAY)
        return if (isWeekendNight) {
            BedtimeWindow(
                startHour = settings.weekendBedtimeStartHour,
                startMinute = 0,
                endHour = settings.weekendBedtimeEndHour,
                endMinute = 0,
                isWeekendSchedule = true
            )
        } else {
            BedtimeWindow(
                startHour = settings.bedtimeStartHour,
                startMinute = settings.bedtimeStartMinute,
                endHour = settings.bedtimeEndHour,
                endMinute = settings.bedtimeEndMinute,
                isWeekendSchedule = false
            )
        }
    }

    fun getUpcomingBedtimeWindow(
        settings: ParentalSettings,
        calendar: Calendar = Calendar.getInstance()
    ): BedtimeWindow {
        return bedtimeWindowForNight(settings, calendar.get(Calendar.DAY_OF_WEEK))
    }

    fun isBedtimeActive(
        settings: ParentalSettings,
        calendar: Calendar = Calendar.getInstance()
    ): Boolean {
        if (!settings.bedtimeEnabled) return false

        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val currentMinutes = hour * 60 + minute
        val todayDay = calendar.get(Calendar.DAY_OF_WEEK)
        val yesterdayDay = if (todayDay == Calendar.SUNDAY) Calendar.SATURDAY else todayDay - 1

        // 1. Check today's bedtime schedule (evening start or daytime range; post-midnight starts < 4 AM belong to yesterday night)
        val todayWindow = bedtimeWindowForNight(settings, todayDay)
        val todayStart = todayWindow.startHour * 60 + todayWindow.startMinute
        val todayEnd = todayWindow.endHour * 60 + todayWindow.endMinute
        val activeFromToday = when {
            todayStart < todayEnd -> todayWindow.startHour >= 4 && currentMinutes in todayStart until todayEnd
            todayStart > todayEnd -> currentMinutes >= todayStart
            else -> false
        }
        if (activeFromToday) return true

        // 2. Check yesterday night's overnight or post-midnight carryover (early morning before endHour)
        val yesterdayWindow = bedtimeWindowForNight(settings, yesterdayDay)
        val yesterdayStart = yesterdayWindow.startHour * 60 + yesterdayWindow.startMinute
        val yesterdayEnd = yesterdayWindow.endHour * 60 + yesterdayWindow.endMinute
        return when {
            yesterdayStart > yesterdayEnd -> currentMinutes < yesterdayEnd
            yesterdayStart < yesterdayEnd && yesterdayWindow.startHour < 4 -> currentMinutes in yesterdayStart until yesterdayEnd
            else -> false
        }
    }

    fun isMorningAlarmLockActive(
        settings: ParentalSettings,
        calendar: Calendar = Calendar.getInstance()
    ): Boolean {
        if (!settings.morningAlarmLockEnabled) return false
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val currentMinutes = hour * 60 + minute
        val alarmMinutes = settings.morningAlarmHour * 60 + settings.morningAlarmMinute
        return currentMinutes in 0 until alarmMinutes
    }

    fun setBedtimeCustomMessage(message: String) {
        viewModelScope.launch {
            repository.setBedtimeCustomMessage(message)
        }
    }

    fun setMorningAlarmLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMorningAlarmLockEnabled(enabled)
        }
    }

    fun setMorningAlarmSchedule(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setMorningAlarmSchedule(hour, minute)
        }
    }

    fun setMorningAlarmCustomMessage(message: String) {
        viewModelScope.launch {
            repository.setMorningAlarmCustomMessage(message)
        }
    }

    fun setBedtimeWindDownEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBedtimeWindDownEnabled(enabled)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setBedtimeWindDownMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setBedtimeWindDownMinutes(minutes)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setHomeLayoutMode(mode: String) {
        viewModelScope.launch {
            repository.setHomeLayoutMode(mode)
        }
    }

    fun toggleHomeLayoutMode(currentMode: String) {
        val next = if (currentMode.equals("GRID", ignoreCase = true)) "ROWS" else "GRID"
        setHomeLayoutMode(next)
    }

    fun setShowRecentlyUsedRow(show: Boolean) {
        viewModelScope.launch {
            repository.setShowRecentlyUsedRow(show)
        }
    }

    fun addChoreReward(title: String, bonusMinutes: Int, profileId: Int = 0) {
        viewModelScope.launch {
            repository.addChoreReward(title, bonusMinutes, profileId)
        }
    }

    fun deleteChoreReward(choreId: Int) {
        viewModelScope.launch {
            repository.deleteChoreReward(choreId)
        }
    }

    fun awardChoreReward(chore: ChoreReward) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val effectiveLimit = getEffectiveDailyLimitMinutes(settings)
            repository.awardChoreReward(chore.id, chore.bonusMinutes, effectiveLimit)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun buildWeeklyUsageReportCsv(): String {
        val state = _uiState.value as? LauncherUiState.Success ?: return ""
        return UsageReportExporter.formatCsv(
            profileName = state.settings.profileName,
            dailyLimitMinutes = state.effectiveDailyLimitMinutes,
            todayDateKey = repository.getCurrentDateString(),
            usageTodayMs = state.settings.usageTodayMs,
            weeklyUsage = state.weeklyUsage,
            restrictions = state.restrictions,
            recentLogs = state.recentLogs
        )
    }

    fun buildWeeklyUsageReportText(context: android.content.Context? = null): String {
        val state = _uiState.value as? LauncherUiState.Success ?: return ""
        val labels = if (context != null) {
            UsageReportExporter.UsageReportLabels(
                title = context.getString(R.string.report_title),
                defaultProfile = context.getString(R.string.default_profile_name),
                unlimited = context.getString(R.string.unlimited_play),
                formatLimitPerDay = { mins -> context.getString(R.string.profiles_limit_summary, mins) },
                formatMetaLine = { profile, date, limit ->
                    context.getString(R.string.report_meta_line, profile, date, limit)
                },
                formatTotalsLine = { today, total, avg ->
                    context.getString(R.string.report_totals_line, today, total, avg)
                },
                last7DaysHeader = context.getString(R.string.report_last_7_days),
                formatDayMins = { date, mins ->
                    "  - $date: ${context.getString(R.string.logs_weekly_mins_short, mins)}"
                },
                todayAppsHeader = context.getString(R.string.logs_today_app_usage_title),
                formatAppUsage = { name, mins ->
                    "  - $name: ${context.getString(R.string.logs_weekly_mins_short, mins)}"
                },
                formatAppUsageWithLimit = { name, mins, limit ->
                    "  - ${context.getString(R.string.report_app_usage_limit_item, name, mins, limit)}"
                },
                mostLaunchedHeader = context.getString(R.string.report_most_launched),
                formatLaunchLine = { name, count ->
                    "  - $name: ${context.getString(R.string.logs_launch_count, count)}"
                }
            )
        } else {
            UsageReportExporter.UsageReportLabels()
        }
        return UsageReportExporter.formatPlainTextSummary(
            profileName = state.settings.profileName,
            dailyLimitMinutes = state.effectiveDailyLimitMinutes,
            todayDateKey = repository.getCurrentDateString(),
            usageTodayMs = state.settings.usageTodayMs,
            weeklyUsage = state.weeklyUsage,
            restrictions = state.restrictions,
            recentLogs = state.recentLogs,
            labels = labels
        )
    }

    fun exportWeeklyReportCsvToUri(
        context: android.content.Context,
        uri: android.net.Uri,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val ok = try {
                val csv = buildWeeklyUsageReportCsv()
                if (csv.isBlank()) return@launch onResult(false)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: return@withContext false
                    true
                }
            } catch (_: Exception) {
                false
            }
            onResult(ok)
        }
    }

    fun shareWeeklyReportSummary(context: android.content.Context) {
        val summary = buildWeeklyUsageReportText(context)
        if (summary.isBlank()) return
        try {
            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, context.getString(R.string.share_report_chooser_title))
                putExtra(android.content.Intent.EXTRA_TEXT, summary)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = android.content.Intent.createChooser(
                shareIntent,
                context.getString(R.string.share_report_chooser_title)
            ).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.toast_share_unable),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun addKidProfile(
        name: String,
        avatarColorKey: String = "OCEAN",
        dailyLimitMinutes: Int = 60,
        bedtimeStartHour: Int = 21,
        bedtimeEndHour: Int = 6
    ) {
        viewModelScope.launch {
            repository.addKidProfile(
                name = name,
                avatarColorKey = avatarColorKey,
                dailyLimitMinutes = dailyLimitMinutes,
                bedtimeStartHour = bedtimeStartHour,
                bedtimeEndHour = bedtimeEndHour
            )
        }
    }

    fun updateKidProfile(
        profileId: Int,
        name: String,
        avatarColorKey: String,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartHour: Int,
        bedtimeEndHour: Int,
        blockedPackages: Set<String>
    ) {
        viewModelScope.launch {
            repository.updateKidProfile(
                profileId = profileId,
                name = name,
                avatarColorKey = avatarColorKey,
                dailyLimitMinutes = dailyLimitMinutes,
                bedtimeEnabled = bedtimeEnabled,
                bedtimeStartHour = bedtimeStartHour,
                bedtimeEndHour = bedtimeEndHour,
                blockedPackages = blockedPackages
            )
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun switchKidProfile(profileId: Int) {
        viewModelScope.launch {
            repository.switchKidProfile(profileId)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun deleteKidProfile(profileId: Int) {
        viewModelScope.launch {
            repository.deleteKidProfile(profileId)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun setAmbientClockEnabled(enabled: Boolean) {
        if (!enabled) {
            isAmbientClockActive = false
        }
        viewModelScope.launch {
            repository.setAmbientClockEnabled(enabled)
        }
    }

    fun setAmbientIdleMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setAmbientIdleMinutes(minutes)
        }
    }

    fun setAmbientFamilyMessage(message: String) {
        viewModelScope.launch {
            repository.setAmbientFamilyMessage(message)
        }
    }

    fun setAmbientBurnInDriftEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAmbientBurnInDriftEnabled(enabled)
        }
    }

    fun setAmbientNightDimEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAmbientNightDimEnabled(enabled)
        }
    }

    fun setAmbientScheduledMessages(morning: String, afternoon: String, evening: String) {
        viewModelScope.launch {
            repository.setAmbientScheduledMessages(morning, afternoon, evening)
        }
    }

    fun rateApp(context: android.content.Context) {
        viewModelScope.launch {
            repository.setHasRatedApp(true)
            try {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("market://details?id=${context.packageName}")
                ).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    val webIntent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                    ).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                } catch (_: Exception) {
                    android.widget.Toast.makeText(context, context.getString(R.string.toast_rating_thank_you), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun shareApp(context: android.content.Context) {
        viewModelScope.launch {
            repository.setHasSharedApp(true)
            try {
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        android.content.Intent.EXTRA_TEXT,
                        context.getString(R.string.share_app_text, context.packageName)
                    )
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = android.content.Intent.createChooser(shareIntent, context.getString(R.string.share_app_chooser_title)).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, context.getString(R.string.toast_share_unable), android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openDefaultLauncherSettings(context: android.content.Context) {
        try {
            val homeIntent = android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(homeIntent)
        } catch (_: Exception) {
            try {
                val settingsIntent = android.content.Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
            } catch (_: Exception) {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.toast_default_launcher_unavailable),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun completeOnboarding(
        themeMode: String,
        dailyLimitMinutes: Int,
        customPin: String? = null,
        securityQuestion: String? = null,
        securityAnswer: String? = null
    ) {
        viewModelScope.launch {
            _themeMode.value = themeMode
            repository.completeOnboarding(
                themeMode = themeMode,
                dailyLimitMinutes = dailyLimitMinutes,
                customPin = customPin,
                securityQuestion = securityQuestion,
                securityAnswer = securityAnswer
            )
            showOnboardingOverride = false
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun replayOnboarding() {
        showParentalSettings = false
        showOnboardingOverride = true
        _clockTick.value = System.currentTimeMillis()
    }

    fun cancelReplayOnboarding() {
        showOnboardingOverride = false
        _clockTick.value = System.currentTimeMillis()
    }

    fun shouldShowRatingPrompt(settings: ParentalSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!settings.hasCompletedOnboarding || settings.hasRatedApp || settings.hasDismissedRatingPrompt) {
            return false
        }
        val cooldownPassed = (nowMs - settings.lastPromptTimestampMs) >= LauncherRepository.MIN_PROMPT_COOLDOWN_MS
        return settings.appLaunchCount >= settings.nextPromptLaunchThreshold && cooldownPassed
    }

    fun shouldShowSharePrompt(settings: ParentalSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!settings.hasCompletedOnboarding || !settings.hasRatedApp || settings.hasSharedApp || settings.hasDismissedSharePrompt) {
            return false
        }
        val cooldownPassed = (nowMs - settings.lastPromptTimestampMs) >= LauncherRepository.MIN_PROMPT_COOLDOWN_MS
        return settings.appLaunchCount >= settings.nextPromptLaunchThreshold && cooldownPassed
    }

    fun dismissBedtimeWarning(todayKey: String) {
        bedtimeWarningDismissedForDay = todayKey
    }

    fun dismissRatingPrompt(permanent: Boolean) {
        viewModelScope.launch {
            repository.dismissRatingPrompt(permanent)
        }
    }

    fun dismissSharePrompt(permanent: Boolean) {
        viewModelScope.launch {
            repository.dismissSharePrompt(permanent)
        }
    }

    override fun onCleared() {
        super.onCleared()
        trackingJob?.cancel()
    }
}
