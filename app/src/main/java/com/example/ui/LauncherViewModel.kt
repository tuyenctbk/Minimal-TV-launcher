package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppDetail
import com.example.data.AppRestriction
import com.example.data.LaunchLog
import com.example.data.LauncherRepository
import com.example.data.ParentalSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
        val remainingScreentimeMs: Long
    ) : LauncherUiState
}

enum class LockReason {
    NONE,
    SCREENTIME,
    BEDTIME
}

data class LauncherAppItem(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val activityName: String,
    val isBlocked: Boolean,
    val category: String = "Other"
)

class LauncherViewModel(
    private val repository: LauncherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LauncherUiState>(LauncherUiState.Loading)
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    // Temporary parent override state (e.g., bypass screen lock for parents' session)
    private val _isParentBypassed = MutableStateFlow(false)
    val isParentBypassed: StateFlow<Boolean> = _isParentBypassed.asStateFlow()

    // Cached installed apps loaded off the main thread (eliminates polling PackageManager every tick)
    private val _installedApps = MutableStateFlow<List<AppDetail>>(emptyList())

    // Periodic clock tick so bedtime lock triggers accurately even when dailyLimitMinutes == 0
    private val _clockTick = MutableStateFlow(0L)

    // Current category filter on main screen
    var selectedCategory by mutableStateOf("All")

    fun selectCategory(cat: String) {
        selectedCategory = cat
    }

    // Theme mode flow (DARK or LIGHT)
    private val _themeMode = MutableStateFlow("DARK")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    // Screen navigation overlay states (not Room managed to avoid DB roundtrips)
    var showParentalSettings by mutableStateOf(false)
    var showOnboardingOverride by mutableStateOf(false)
    var showPinPromptForSettings by mutableStateOf(false)
    var showPinRecoveryDialog by mutableStateOf(false)
    var pinPromptSuccessCallback: (() -> Unit)? by mutableStateOf(null)
    var pinErrorTrigger by mutableIntStateOf(0)
    var bedtimeWarningDismissedForDay by mutableStateOf("")

    private var trackingJob: Job? = null

    init {
        viewModelScope.launch {
            // Initial sync of installed apps on IO thread and increment launch count for session
            repository.syncInstalledApps()
            _installedApps.value = repository.getInstalledAppDetails()
            repository.incrementAppLaunchCount()

            // Combine data flows reactively without touching PackageManager on every DB tick
            combine(
                repository.settingsFlow,
                repository.restrictionsFlow,
                repository.recentLogsFlow,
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
                val fullApps = values[3] as List<AppDetail>
                val bypassed = values[4] as Boolean

                val settings = settingsOpt ?: repository.getSettings()
                _themeMode.value = settings.themeMode

                val restrictionMap = restrictions.associateBy { it.packageName }
                val mappedApps = fullApps.map { detail ->
                    val restriction = restrictionMap[detail.packageName]
                    LauncherAppItem(
                        packageName = detail.packageName,
                        appName = detail.appName,
                        icon = detail.icon,
                        activityName = detail.activityName,
                        isBlocked = restriction?.isBlocked ?: false,
                        category = restriction?.category ?: repository.autoDetectCategory(detail.packageName, detail.appName)
                    )
                }

                // Check Bedtime and Screentime constraints (never lock during first-time onboarding)
                val onboardingPending = !settings.hasCompletedOnboarding || showOnboardingOverride
                val bedtimeActive = !onboardingPending && !bypassed && isBedtimeActive(settings)
                val totalLimitMs = settings.dailyLimitMinutes * 60 * 1000L
                val screentimeExhausted = !onboardingPending && !bypassed && settings.dailyLimitMinutes > 0 && settings.usageTodayMs >= totalLimitMs

                val (isLocked, lockReason) = when {
                    bedtimeActive -> true to LockReason.BEDTIME
                    screentimeExhausted -> true to LockReason.SCREENTIME
                    else -> false to LockReason.NONE
                }

                val remainingMs = if (settings.dailyLimitMinutes > 0) {
                    (totalLimitMs - settings.usageTodayMs).coerceAtLeast(0L)
                } else {
                    -1L // Unlimited
                }

                LauncherUiState.Success(
                    apps = mappedApps,
                    settings = settings,
                    restrictions = restrictions,
                    recentLogs = logs,
                    isLocked = isLocked,
                    lockReason = lockReason,
                    remainingScreentimeMs = remainingMs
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
                // Only count active screentime when onboarding is complete, in kid session, NOT locked, and NOT inside settings
                val shouldCount = state is LauncherUiState.Success &&
                    state.settings.hasCompletedOnboarding &&
                    !showOnboardingOverride &&
                    !isBypassed &&
                    !state.isLocked &&
                    !showParentalSettings
                repository.updateScreentimeTracking(isActive = shouldCount)
                _clockTick.value = System.currentTimeMillis()
            }
        }
    }

    fun verifyPin(enteredPin: String, onCorrect: () -> Unit, onIncorrect: () -> Unit) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            if (enteredPin == settings.pin) {
                onCorrect()
            } else {
                onIncorrect()
            }
        }
    }

    fun setParentPin(newPin: String) {
        viewModelScope.launch {
            repository.setPin(newPin)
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

    fun setRecoveryEmail(email: String) {
        viewModelScope.launch {
            repository.setRecoveryEmail(email)
        }
    }

    fun sendRecoveryOtp(onGenerated: (code: String, email: String) -> Unit) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val otp = repository.generateRecoveryOtp()
            onGenerated(otp, settings.recoveryEmail)
        }
    }

    fun verifyRecoveryOtpAndResetPin(
        otp: String,
        newPin: String,
        onSuccess: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        viewModelScope.launch {
            val success = repository.verifyRecoveryOtpAndResetPin(otp, newPin)
            if (success) {
                onSuccess()
            } else {
                onFailed("")
            }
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
        }
    }

    fun setBedtimeSchedule(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            val settings = repository.getSettings()
            repository.updateSettings(settings.copy(
                bedtimeStartHour = startHour,
                bedtimeEndHour = endHour
            ))
        }
    }

    fun toggleAppBlocked(packageName: String, isBlocked: Boolean) {
        viewModelScope.launch {
            repository.updateAppBlockedStatus(packageName, isBlocked)
        }
    }

    fun logAppLaunch(packageName: String, appName: String) {
        viewModelScope.launch {
            repository.logAppLaunch(packageName, appName)
        }
    }

    fun grantBonusScreentime(minutes: Int) {
        viewModelScope.launch {
            repository.addBonusScreentime(minutes)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun bypassLockWithParentSession() {
        _isParentBypassed.value = true
    }

    fun lockParentSession() {
        _isParentBypassed.value = false
        showParentalSettings = false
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

    fun isBedtimeActive(settings: ParentalSettings): Boolean {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val currentMinutes = hour * 60 + minute
        val startMinutes = settings.bedtimeStartHour * 60 + settings.bedtimeStartMinute
        val endMinutes = settings.bedtimeEndHour * 60 + settings.bedtimeEndMinute

        return if (startMinutes < endMinutes) {
            currentMinutes in startMinutes until endMinutes
        } else if (startMinutes > endMinutes) {
            currentMinutes >= startMinutes || currentMinutes < endMinutes
        } else {
            false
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

    fun completeOnboarding(themeMode: String, dailyLimitMinutes: Int, customPin: String? = null) {
        viewModelScope.launch {
            _themeMode.value = themeMode
            repository.completeOnboarding(
                themeMode = themeMode,
                dailyLimitMinutes = dailyLimitMinutes,
                customPin = customPin
            )
            showOnboardingOverride = false
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun replayOnboarding() {
        showParentalSettings = false
        showOnboardingOverride = true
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
