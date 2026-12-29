package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LauncherRepository(
    private val context: Context,
    private val dao: LauncherDao
) {
    companion object {
        const val INITIAL_PROMPT_LAUNCH_THRESHOLD = 30
        const val PROMPT_SNOOZE_LAUNCHES = 50
        const val POST_RATE_SHARE_DELAY_LAUNCHES = 40
        const val MIN_PROMPT_COOLDOWN_MS = 14L * 24 * 60 * 60 * 1000 // 14 days
    }

    val settingsFlow: Flow<ParentalSettings?> = dao.getSettingsFlow()
    val restrictionsFlow: Flow<List<AppRestriction>> = dao.getAllAppRestrictionsFlow()
    val recentLogsFlow: Flow<List<LaunchLog>> = dao.getRecentLogsFlow()
    val last7DaysUsageFlow: Flow<List<DailyUsageRecord>> = dao.getLast7DaysUsageFlow()
    val choreRewardsFlow: Flow<List<ChoreReward>> = dao.getAllChoreRewardsFlow()
    val kidProfilesFlow: Flow<List<KidProfile>> = dao.getAllKidProfilesFlow()

    suspend fun ensureDefaultKidProfile() {
        val existing = dao.getAllKidProfiles()
        val settings = getSettings()
        if (existing.isEmpty()) {
            val todayStr = getCurrentDateString()
            val defaultName = settings.profileName.ifBlank { context.getString(R.string.default_profile_name) }
            val currentBlocked = encodeBlockedPackages(
                dao.getAllAppRestrictions().filter { it.isBlocked }.map { it.packageName }.toSet()
            )
            val newId = dao.insertKidProfile(
                KidProfile(
                    name = defaultName,
                    avatarColorKey = settings.accentTheme.ifBlank { "INDIGO" },
                    dailyLimitMinutes = settings.dailyLimitMinutes,
                    weekendDailyLimitEnabled = settings.weekendDailyLimitEnabled,
                    weekendDailyLimitMinutes = settings.weekendDailyLimitMinutes,
                    bedtimeEnabled = settings.bedtimeEnabled,
                    bedtimeStartHour = settings.bedtimeStartHour,
                    bedtimeEndHour = settings.bedtimeEndHour,
                    weekendBedtimeEnabled = settings.weekendBedtimeEnabled,
                    weekendBedtimeStartHour = settings.weekendBedtimeStartHour,
                    weekendBedtimeEndHour = settings.weekendBedtimeEndHour,
                    usageTodayMs = settings.usageTodayMs,
                    lastActiveDate = settings.lastActiveDate.ifBlank { todayStr },
                    isActive = true,
                    blockedPackagesCsv = currentBlocked
                )
            ).toInt()
            dao.saveSettings(settings.copy(activeProfileId = newId, profileName = defaultName))
        } else if (settings.activeProfileId == 0 || existing.none { it.id == settings.activeProfileId }) {
            val active = existing.firstOrNull { it.isActive } ?: existing.first()
            dao.clearActiveKidProfiles()
            dao.setActiveKidProfile(active.id)
            dao.saveSettings(settings.copy(activeProfileId = active.id))
        }
    }

    private suspend fun syncActiveProfileFromSettings(settings: ParentalSettings) {
        if (settings.activeProfileId <= 0) return
        val existing = dao.getKidProfileById(settings.activeProfileId) ?: return
        val currentBlocked = encodeBlockedPackages(
            dao.getAllAppRestrictions().filter { it.isBlocked }.map { it.packageName }.toSet()
        )
        dao.insertKidProfile(
            existing.copy(
                name = settings.profileName.ifBlank { existing.name },
                dailyLimitMinutes = settings.dailyLimitMinutes,
                weekendDailyLimitEnabled = settings.weekendDailyLimitEnabled,
                weekendDailyLimitMinutes = settings.weekendDailyLimitMinutes,
                bedtimeEnabled = settings.bedtimeEnabled,
                bedtimeStartHour = settings.bedtimeStartHour,
                bedtimeEndHour = settings.bedtimeEndHour,
                weekendBedtimeEnabled = settings.weekendBedtimeEnabled,
                weekendBedtimeStartHour = settings.weekendBedtimeStartHour,
                weekendBedtimeEndHour = settings.weekendBedtimeEndHour,
                usageTodayMs = settings.usageTodayMs,
                lastActiveDate = settings.lastActiveDate,
                isActive = true,
                blockedPackagesCsv = currentBlocked
            )
        )
    }

    private suspend fun applyBlockedPackagesToRestrictions(blockedPackages: Set<String>) {
        val all = dao.getAllAppRestrictions()
        if (all.isEmpty()) return
        val updated = all.mapNotNull { item ->
            val shouldBlock = item.packageName in blockedPackages
            if (item.isBlocked != shouldBlock) item.copy(isBlocked = shouldBlock) else null
        }
        if (updated.isNotEmpty()) {
            dao.insertAppRestrictions(updated)
        }
    }

    private suspend fun syncActiveProfileBlockedFromRestrictions() {
        val settings = getSettings()
        if (settings.activeProfileId <= 0) return
        val active = dao.getKidProfileById(settings.activeProfileId) ?: return
        val currentBlocked = encodeBlockedPackages(
            dao.getAllAppRestrictions().filter { it.isBlocked }.map { it.packageName }.toSet()
        )
        if (active.blockedPackagesCsv != currentBlocked) {
            dao.insertKidProfile(active.copy(blockedPackagesCsv = currentBlocked))
        }
    }

    suspend fun addKidProfile(
        name: String,
        avatarColorKey: String = "OCEAN",
        dailyLimitMinutes: Int = 60,
        bedtimeStartHour: Int = 21,
        bedtimeEndHour: Int = 6,
        blockedPackages: Set<String> = emptySet()
    ): Int {
        val cleanName = name.trim().take(32)
        if (cleanName.isEmpty()) return -1
        val existing = dao.getAllKidProfiles()
        if (existing.size >= 6) return -1
        val safeColor = avatarColorKey.uppercase(Locale.ROOT).let {
            if (it in listOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE")) it else "OCEAN"
        }
        return dao.insertKidProfile(
            KidProfile(
                name = cleanName,
                avatarColorKey = safeColor,
                dailyLimitMinutes = dailyLimitMinutes.coerceIn(0, 720),
                bedtimeEnabled = true,
                bedtimeStartHour = bedtimeStartHour.coerceIn(0, 23),
                bedtimeEndHour = bedtimeEndHour.coerceIn(0, 23),
                usageTodayMs = 0L,
                lastActiveDate = getCurrentDateString(),
                isActive = existing.isEmpty(),
                blockedPackagesCsv = encodeBlockedPackages(blockedPackages)
            )
        ).toInt()
    }

    suspend fun updateKidProfile(
        profileId: Int,
        name: String,
        avatarColorKey: String,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartHour: Int,
        bedtimeEndHour: Int,
        blockedPackages: Set<String>
    ): Boolean {
        val existing = dao.getKidProfileById(profileId) ?: return false
        val cleanName = name.trim().take(32).ifEmpty { existing.name }
        val safeColor = avatarColorKey.uppercase(Locale.ROOT).let {
            if (it in listOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE")) it else existing.avatarColorKey
        }
        val safeLimit = dailyLimitMinutes.coerceIn(0, 720)
        val safeStart = bedtimeStartHour.coerceIn(0, 23)
        val safeEnd = bedtimeEndHour.coerceIn(0, 23)
        val blockedCsv = encodeBlockedPackages(blockedPackages)
        val updated = existing.copy(
            name = cleanName,
            avatarColorKey = safeColor,
            dailyLimitMinutes = safeLimit,
            bedtimeEnabled = bedtimeEnabled,
            bedtimeStartHour = safeStart,
            bedtimeEndHour = safeEnd,
            blockedPackagesCsv = blockedCsv
        )
        dao.insertKidProfile(updated)
        val currentSettings = getSettings()
        if (currentSettings.activeProfileId == profileId) {
            dao.saveSettings(
                currentSettings.copy(
                    profileName = cleanName,
                    dailyLimitMinutes = safeLimit,
                    bedtimeEnabled = bedtimeEnabled,
                    bedtimeStartHour = safeStart,
                    bedtimeEndHour = safeEnd
                )
            )
            applyBlockedPackagesToRestrictions(blockedPackages)
        }
        return true
    }

    suspend fun switchKidProfile(profileId: Int): Boolean {
        val target = dao.getKidProfileById(profileId) ?: return false
        val currentSettings = getSettings()
        if (currentSettings.activeProfileId != profileId) {
            syncActiveProfileFromSettings(currentSettings)
        }
        val todayStr = getCurrentDateString()
        val freshUsageMs = if (target.lastActiveDate == todayStr) target.usageTodayMs else 0L
        dao.clearActiveKidProfiles()
        dao.setActiveKidProfile(target.id)
        val refreshedTarget = target.copy(
            usageTodayMs = freshUsageMs,
            lastActiveDate = todayStr,
            isActive = true
        )
        dao.insertKidProfile(refreshedTarget)
        applyBlockedPackagesToRestrictions(parseBlockedPackages(refreshedTarget.blockedPackagesCsv))
        dao.saveSettings(
            currentSettings.copy(
                activeProfileId = refreshedTarget.id,
                profileName = refreshedTarget.name,
                dailyLimitMinutes = refreshedTarget.dailyLimitMinutes,
                weekendDailyLimitEnabled = refreshedTarget.weekendDailyLimitEnabled,
                weekendDailyLimitMinutes = refreshedTarget.weekendDailyLimitMinutes,
                bedtimeEnabled = refreshedTarget.bedtimeEnabled,
                bedtimeStartHour = refreshedTarget.bedtimeStartHour,
                bedtimeEndHour = refreshedTarget.bedtimeEndHour,
                weekendBedtimeEnabled = refreshedTarget.weekendBedtimeEnabled,
                weekendBedtimeStartHour = refreshedTarget.weekendBedtimeStartHour,
                weekendBedtimeEndHour = refreshedTarget.weekendBedtimeEndHour,
                usageTodayMs = freshUsageMs,
                lastActiveDate = todayStr,
                lastActiveTimestamp = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun deleteKidProfile(profileId: Int): Boolean {
        val all = dao.getAllKidProfiles()
        if (all.size <= 1) return false
        val currentSettings = getSettings()
        if (currentSettings.activeProfileId == profileId) {
            val fallback = all.firstOrNull { it.id != profileId } ?: return false
            switchKidProfile(fallback.id)
        }
        dao.resetChoreProfileAssignments(profileId)
        dao.deleteKidProfile(profileId)
        return true
    }

    suspend fun setAmbientClockEnabled(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(ambientClockEnabled = enabled))
    }

    suspend fun setAmbientIdleMinutes(minutes: Int) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(ambientIdleMinutes = minutes.coerceIn(0, 60)))
    }

    suspend fun setAmbientFamilyMessage(message: String) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(ambientFamilyMessage = message.trim().take(160)))
    }

    suspend fun setAmbientBurnInDriftEnabled(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(ambientBurnInDriftEnabled = enabled))
    }

    suspend fun setAmbientNightDimEnabled(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(ambientNightDimEnabled = enabled))
    }

    suspend fun setAmbientScheduledMessages(
        morning: String,
        afternoon: String,
        evening: String
    ) {
        val settings = getSettings()
        dao.saveSettings(
            settings.copy(
                ambientMorningMessage = morning.trim().take(160),
                ambientAfternoonMessage = afternoon.trim().take(160),
                ambientEveningMessage = evening.trim().take(160)
            )
        )
    }

    suspend fun addChoreReward(title: String, bonusMinutes: Int, profileId: Int = 0) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty()) return
        dao.insertChoreReward(
            ChoreReward(
                title = cleanTitle,
                bonusMinutes = bonusMinutes.coerceIn(5, 120),
                profileId = profileId.coerceAtLeast(0)
            )
        )
    }

    suspend fun deleteChoreReward(choreId: Int) {
        dao.deleteChoreReward(choreId)
    }

    suspend fun awardChoreReward(choreId: Int, bonusMinutes: Int, effectiveLimitMinutes: Int? = null) {
        val todayStr = getCurrentDateString()
        dao.markChoreAwarded(choreId, todayStr)
        addBonusScreentime(bonusMinutes.coerceIn(1, 120), effectiveLimitMinutes)
    }

    suspend fun getSettings(): ParentalSettings {
        val existing = dao.getSettings()
        if (existing == null) {
            val now = System.currentTimeMillis()
            val defaultSettings = ParentalSettings(
                profileName = context.getString(R.string.default_profile_name),
                pin = "0000",
                lastActiveDate = getCurrentDateString(),
                nextPromptLaunchThreshold = INITIAL_PROMPT_LAUNCH_THRESHOLD,
                hasCompletedOnboarding = false,
                lastPromptTimestampMs = now
            )
            dao.saveSettings(defaultSettings)
            return defaultSettings
        }
        return existing
    }

    suspend fun updateSettings(settings: ParentalSettings) {
        dao.saveSettings(settings)
        syncActiveProfileFromSettings(settings)
    }

    suspend fun setProfileName(name: String) {
        val settings = getSettings()
        val updated = settings.copy(profileName = name)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setPin(newPin: String) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(pin = newPin))
    }

    suspend fun setThemeMode(themeMode: String) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(themeMode = themeMode))
    }

    suspend fun incrementAppLaunchCount() {
        val settings = getSettings()
        dao.saveSettings(settings.copy(appLaunchCount = settings.appLaunchCount + 1))
    }

    suspend fun completeOnboarding(
        themeMode: String,
        dailyLimitMinutes: Int,
        customPin: String? = null,
        securityQuestion: String? = null,
        securityAnswer: String? = null
    ) {
        val settings = getSettings()
        val updatedPin = if (!customPin.isNullOrBlank() && customPin.length == 4) customPin else settings.pin
        val cleanQuestion = securityQuestion?.trim().orEmpty()
        val cleanAnswer = securityAnswer?.trim().orEmpty()
        val hasNewSecurityQ = cleanQuestion.isNotEmpty() && cleanAnswer.length >= 2
        val updatedQuestion = if (hasNewSecurityQ) cleanQuestion else settings.securityQuestion
        val updatedAnswerHash = if (hasNewSecurityQ) SecurityUtils.hashAnswer(cleanAnswer) else settings.securityAnswerHash
        val saved = settings.copy(
            themeMode = themeMode,
            dailyLimitMinutes = dailyLimitMinutes,
            pin = updatedPin,
            securityQuestion = updatedQuestion,
            securityAnswerHash = updatedAnswerHash,
            hasCompletedOnboarding = true,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        dao.saveSettings(saved)
        syncActiveProfileFromSettings(saved)
    }

    suspend fun setHasRatedApp(rated: Boolean) {
        val settings = getSettings()
        val now = System.currentTimeMillis()
        dao.saveSettings(
            settings.copy(
                hasRatedApp = rated,
                hasDismissedRatingPrompt = rated,
                lastPromptTimestampMs = now,
                nextPromptLaunchThreshold = settings.appLaunchCount + POST_RATE_SHARE_DELAY_LAUNCHES
            )
        )
    }

    suspend fun setHasSharedApp(shared: Boolean) {
        val settings = getSettings()
        dao.saveSettings(
            settings.copy(
                hasSharedApp = shared,
                hasDismissedSharePrompt = shared,
                lastPromptTimestampMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun dismissRatingPrompt(permanent: Boolean) {
        val settings = getSettings()
        val now = System.currentTimeMillis()
        if (permanent) {
            dao.saveSettings(
                settings.copy(
                    hasDismissedRatingPrompt = true,
                    lastPromptTimestampMs = now
                )
            )
        } else {
            dao.saveSettings(
                settings.copy(
                    nextPromptLaunchThreshold = settings.appLaunchCount + PROMPT_SNOOZE_LAUNCHES,
                    lastPromptTimestampMs = now
                )
            )
        }
    }

    suspend fun dismissSharePrompt(permanent: Boolean) {
        val settings = getSettings()
        val now = System.currentTimeMillis()
        if (permanent) {
            dao.saveSettings(
                settings.copy(
                    hasDismissedSharePrompt = true,
                    lastPromptTimestampMs = now
                )
            )
        } else {
            dao.saveSettings(
                settings.copy(
                    nextPromptLaunchThreshold = settings.appLaunchCount + PROMPT_SNOOZE_LAUNCHES,
                    lastPromptTimestampMs = now
                )
            )
        }
    }

    suspend fun setSecurityQuestion(question: String, plainAnswer: String): Boolean {
        val cleanQuestion = question.trim()
        val hashedAnswer = SecurityUtils.hashAnswer(plainAnswer)
        if (cleanQuestion.isEmpty() || hashedAnswer.isEmpty()) return false
        val settings = getSettings()
        dao.saveSettings(
            settings.copy(
                securityQuestion = cleanQuestion,
                securityAnswerHash = hashedAnswer
            )
        )
        return true
    }

    suspend fun verifySecurityAnswer(answer: String): Boolean {
        val settings = getSettings()
        if (settings.securityQuestion.isBlank() || settings.securityAnswerHash.isBlank()) {
            return false
        }
        return SecurityUtils.verifyAnswer(answer, settings.securityAnswerHash)
    }

    suspend fun verifySecurityAnswerAndResetPin(answer: String, newPin: String): Boolean {
        val cleanPin = newPin.trim()
        if (cleanPin.length != 4 || !cleanPin.all { it.isDigit() }) {
            return false
        }
        if (!verifySecurityAnswer(answer)) {
            return false
        }
        setPin(cleanPin)
        return true
    }

    suspend fun setParentAutoLockMinutes(minutes: Int) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(parentAutoLockMinutes = minutes.coerceAtLeast(0)))
    }

    suspend fun setBedtimeEnabled(enabled: Boolean) {
        val settings = getSettings()
        val updated = settings.copy(bedtimeEnabled = enabled)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setWeekendBedtimeEnabled(enabled: Boolean) {
        val settings = getSettings()
        val updated = settings.copy(weekendBedtimeEnabled = enabled)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setWeekendBedtimeSchedule(startHour: Int, endHour: Int) {
        val settings = getSettings()
        val updated = settings.copy(
            weekendBedtimeStartHour = startHour,
            weekendBedtimeEndHour = endHour
        )
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setWeekendDailyLimitEnabled(enabled: Boolean) {
        val settings = getSettings()
        val updated = settings.copy(weekendDailyLimitEnabled = enabled)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setWeekendDailyLimitMinutes(minutes: Int) {
        val settings = getSettings()
        val updated = settings.copy(weekendDailyLimitMinutes = minutes.coerceAtLeast(0))
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
    }

    suspend fun setGridDensity(density: String) {
        val normalized = when (density.uppercase(Locale.ROOT)) {
            "COMPACT", "LARGE" -> density.uppercase(Locale.ROOT)
            else -> "COMFORTABLE"
        }
        val settings = getSettings()
        dao.saveSettings(settings.copy(gridDensity = normalized))
    }

    suspend fun setAppSortOrder(sortOrder: String) {
        val normalized = if (sortOrder.equals("MOST_USED", ignoreCase = true)) "MOST_USED" else "AZ"
        val settings = getSettings()
        dao.saveSettings(settings.copy(appSortOrder = normalized))
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(use24HourClock = use24Hour))
    }

    suspend fun setTvPaused(paused: Boolean, durationMinutes: Int = 0) {
        val settings = getSettings()
        val pauseUntil = if (paused && durationMinutes > 0) {
            System.currentTimeMillis() + durationMinutes * 60_000L
        } else {
            0L
        }
        dao.saveSettings(
            settings.copy(
                isTvPaused = paused,
                pauseUntilTimestampMs = pauseUntil
            )
        )
    }

    suspend fun setHomeworkMode(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(isHomeworkMode = enabled))
    }

    suspend fun setBedtimeCustomMessage(message: String) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(bedtimeCustomMessage = message))
    }

    suspend fun setMorningAlarmLockEnabled(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(morningAlarmLockEnabled = enabled))
    }

    suspend fun setMorningAlarmSchedule(hour: Int, minute: Int) {
        val settings = getSettings()
        dao.saveSettings(
            settings.copy(
                morningAlarmHour = hour.coerceIn(0, 23),
                morningAlarmMinute = minute.coerceIn(0, 59)
            )
        )
    }

    suspend fun setMorningAlarmCustomMessage(message: String) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(morningAlarmCustomMessage = message))
    }

    suspend fun setBedtimeWindDownEnabled(enabled: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(bedtimeWindDownEnabled = enabled))
    }

    suspend fun setBedtimeWindDownMinutes(minutes: Int) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(bedtimeWindDownMinutes = minutes.coerceIn(5, 60)))
    }

    suspend fun setHomeLayoutMode(mode: String) {
        val normalized = if (mode.equals("GRID", ignoreCase = true)) "GRID" else "ROWS"
        val settings = getSettings()
        dao.saveSettings(settings.copy(homeLayoutMode = normalized))
    }

    suspend fun setShowRecentlyUsedRow(show: Boolean) {
        val settings = getSettings()
        dao.saveSettings(settings.copy(showRecentlyUsedRow = show))
    }

    suspend fun clearExpiredPauseIfNeeded(nowMs: Long = System.currentTimeMillis()): Boolean {
        val settings = getSettings()
        if (settings.isTvPaused && settings.pauseUntilTimestampMs > 0L && nowMs >= settings.pauseUntilTimestampMs) {
            dao.saveSettings(settings.copy(isTvPaused = false, pauseUntilTimestampMs = 0L))
            return true
        }
        return false
    }

    suspend fun setAccentTheme(accentTheme: String) {
        val normalized = when (accentTheme.uppercase(Locale.ROOT)) {
            "OCEAN", "EMERALD", "AMBER", "ROSE" -> accentTheme.uppercase(Locale.ROOT)
            else -> "INDIGO"
        }
        val settings = getSettings()
        dao.saveSettings(settings.copy(accentTheme = normalized))
    }

    suspend fun setWallpaperPreset(preset: String) {
        val normalized = when (preset.uppercase(Locale.ROOT)) {
            "TWILIGHT", "OCEAN_GLOW", "FOREST_NIGHT" -> preset.uppercase(Locale.ROOT)
            else -> "MINIMAL"
        }
        val settings = getSettings()
        dao.saveSettings(settings.copy(wallpaperPreset = normalized))
    }

    suspend fun updateAppDailyLimit(packageName: String, minutes: Int) {
        dao.updateAppDailyLimit(packageName, minutes.coerceIn(0, 480))
    }

    suspend fun addAppUsage(packageName: String, elapsedMs: Long) {
        if (elapsedMs <= 0L) return
        val cappedMs = elapsedMs.coerceAtMost(4L * 60 * 60 * 1000L) // cap single session at 4h
        val todayStr = getCurrentDateString()
        val existing = dao.getAllAppRestrictions().firstOrNull { it.packageName == packageName } ?: return
        val baseUsage = if (existing.lastUsageDate == todayStr) existing.usageTodayMs else 0L
        dao.updateAppUsage(packageName, baseUsage + cappedMs, todayStr)
    }

    suspend fun resetAppTodayUsage(packageName: String) {
        dao.updateAppUsage(packageName, 0L, getCurrentDateString())
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = getSettings()
        val restrictions = dao.getAllAppRestrictions()
        val chores = dao.getAllChoreRewards()
        val profiles = dao.getAllKidProfiles()
        BackupJsonCodec.encode(settings, restrictions, chores, profiles)
    }

    suspend fun importBackupJson(json: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val currentSettings = getSettings()
            val currentRestrictions = dao.getAllAppRestrictions()
            val decoded = BackupJsonCodec.decode(json, currentSettings, currentRestrictions)
            dao.saveSettings(decoded.settings)
            if (decoded.restrictions.isNotEmpty()) {
                dao.insertAppRestrictions(decoded.restrictions)
            }
            val oldIdToNewId = mutableMapOf<Int, Int>()
            if (decoded.kidProfiles != null) {
                dao.clearKidProfiles()
                if (decoded.kidProfiles.isNotEmpty()) {
                    var activeNewId = 0
                    decoded.kidProfiles.forEach { profile ->
                        val newId = dao.insertKidProfile(profile.copy(id = 0)).toInt()
                        if (profile.id > 0) {
                            oldIdToNewId[profile.id] = newId
                        }
                        if (profile.isActive && activeNewId == 0) {
                            activeNewId = newId
                        }
                    }
                    val restored = dao.getAllKidProfiles()
                    val active = restored.firstOrNull { it.id == activeNewId } ?: restored.first()
                    dao.clearActiveKidProfiles()
                    dao.setActiveKidProfile(active.id)
                    dao.saveSettings(decoded.settings.copy(activeProfileId = active.id))
                } else {
                    ensureDefaultKidProfile()
                }
            }
            if (decoded.choreRewards != null) {
                dao.clearChoreRewards()
                if (decoded.choreRewards.isNotEmpty()) {
                    val existingProfileIds = dao.getAllKidProfiles().map { it.id }.toSet()
                    val remappedChores = decoded.choreRewards.map { chore ->
                        val mappedProfileId = when {
                            chore.profileId <= 0 -> 0
                            decoded.kidProfiles != null -> oldIdToNewId[chore.profileId] ?: 0
                            chore.profileId in existingProfileIds -> chore.profileId
                            else -> 0
                        }
                        chore.copy(profileId = mappedProfileId)
                    }
                    dao.insertChoreRewards(remappedChores)
                }
            }
            Result.success(decoded.restrictions.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAppBlockedStatus(packageName: String, isBlocked: Boolean) {
        dao.updateAppBlockedStatus(packageName, isBlocked)
        syncActiveProfileBlockedFromRestrictions()
    }

    suspend fun updateAppPinnedStatus(packageName: String, isPinned: Boolean) {
        dao.updateAppPinnedStatus(packageName, isPinned)
    }

    suspend fun updateAppCategory(packageName: String, category: String) {
        dao.updateAppCategory(packageName, category)
    }

    suspend fun setCategoryBlocked(category: String, isBlocked: Boolean) {
        dao.updateCategoryBlockedStatus(category, isBlocked)
        syncActiveProfileBlockedFromRestrictions()
    }

    suspend fun deleteAppRestriction(packageName: String) {
        dao.deleteAppRestriction(packageName)
        syncActiveProfileBlockedFromRestrictions()
    }

    suspend fun logAppLaunch(packageName: String, appName: String) {
        dao.incrementLaunchCount(packageName)
        dao.insertLaunchLog(LaunchLog(packageName = packageName, appName = appName))
    }

    suspend fun deleteLog(logId: Int) {
        dao.deleteLaunchLog(logId)
    }

    suspend fun clearLogs() {
        dao.clearLaunchLogs()
        dao.resetAllLaunchCounts()
    }

    suspend fun resetTodayUsage() {
        val now = System.currentTimeMillis()
        val todayStr = getCurrentDateString()
        val settings = getSettings()
        val updated = settings.copy(usageTodayMs = 0L, lastActiveTimestamp = now, lastActiveDate = todayStr)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
        dao.upsertDailyUsage(DailyUsageRecord(dateKey = todayStr, usageMs = 0L))
        dao.resetAllAppDailyUsage(todayStr)
    }

    fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun autoDetectCategory(packageName: String, appName: String): String {
        val lower = "$packageName $appName".lowercase()
        return when {
            listOf("game", "play", "minecraft", "roblox", "arcade", "puzzle", "racing", "chess", "mario", "lego", "sonic").any { lower.contains(it) } -> "Games"
            listOf("edu", "learn", "kids", "school", "khan", "duolingo", "math", "book", "read", "study", "science", "abc", "quiz").any { lower.contains(it) } -> "Educational"
            listOf("stream", "video", "tv", "movie", "netflix", "youtube", "disney", "prime", "hulu", "hbo", "plex", "media", "spotify", "music", "audio", "twitch", "tubi").any { lower.contains(it) } -> "Streaming"
            listOf("browser", "chrome", "firefox", "calculator", "clock", "calendar", "desk", "file", "gallery", "settings", "tool", "camera").any { lower.contains(it) } -> "Productivity"
            else -> "Other"
        }
    }

    // This checks and calculates screentime consumed today.
    // Call this periodically to update the active tracking state.
    suspend fun updateScreentimeTracking(isActive: Boolean): ParentalSettings {
        val settings = getSettings()
        val now = System.currentTimeMillis()
        val todayStr = getCurrentDateString()

        val isNewDay = settings.lastActiveDate != todayStr
        if (isNewDay && settings.lastActiveDate.isNotBlank()) {
            dao.upsertDailyUsage(
                DailyUsageRecord(
                    dateKey = settings.lastActiveDate,
                    usageMs = settings.usageTodayMs
                )
            )
        }

        val updatedUsage = if (isNewDay) {
            0L
        } else {
            val diff = now - settings.lastActiveTimestamp
            // Accumulate if active and was updated in the last 2 minutes (prevents jump if device was asleep)
            if (isActive && diff > 0 && diff < 120_000) {
                settings.usageTodayMs + diff
            } else {
                settings.usageTodayMs
            }
        }

        val updated = settings.copy(
            usageTodayMs = updatedUsage,
            lastActiveTimestamp = now,
            lastActiveDate = todayStr
        )
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
        if (isNewDay || updatedUsage != settings.usageTodayMs) {
            dao.upsertDailyUsage(DailyUsageRecord(dateKey = todayStr, usageMs = updatedUsage))
        }
        return updated
    }

    // Extends screentime for today by adding a bonus
    suspend fun addBonusScreentime(minutes: Int, effectiveLimitMinutes: Int? = null) {
        val settings = getSettings()
        val now = System.currentTimeMillis()
        val todayStr = getCurrentDateString()
        val bonusMs = minutes * 60 * 1000L
        val limitMinutes = effectiveLimitMinutes ?: settings.dailyLimitMinutes
        val limitMs = limitMinutes * 60 * 1000L
        // Clamp current usage to daily limit first so granting bonus time always gives the full bonus duration
        val effectiveUsage = if (limitMs > 0L) settings.usageTodayMs.coerceAtMost(limitMs) else settings.usageTodayMs
        val newUsage = (effectiveUsage - bonusMs).coerceAtLeast(0L)
        val updated = settings.copy(usageTodayMs = newUsage, lastActiveTimestamp = now, lastActiveDate = todayStr)
        dao.saveSettings(updated)
        syncActiveProfileFromSettings(updated)
        dao.upsertDailyUsage(DailyUsageRecord(dateKey = todayStr, usageMs = newUsage))
    }

    // Sync physical applications with DB on IO dispatcher
    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val mainApps = pm.queryIntentActivities(mainIntent, 0)

        val tvIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val tvApps = pm.queryIntentActivities(tvIntent, 0)

        // Merge packages uniquely: iterate mainApps first so Leanback TV apps take priority
        val installedMap = mutableMapOf<String, String>()
        for (info in mainApps + tvApps) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg != selfPkg) {
                val label = try {
                    info.loadLabel(pm).toString().ifBlank { pkg }
                } catch (_: Exception) {
                    pkg
                }
                installedMap[pkg] = label
            }
        }

        // Get DB items to preserve settings or insert new ones
        val dbApps = dao.getAllAppRestrictions()
        val dbPkgSet = dbApps.map { it.packageName }.toSet()

        // Clean up uninstalled / deleted apps from database
        val installedPkgs = installedMap.keys
        val orphanedPkgs = dbPkgSet - installedPkgs
        if (orphanedPkgs.isNotEmpty()) {
            dao.deleteAppRestrictions(orphanedPkgs.toList())
        }

        val newRestrictions = mutableListOf<AppRestriction>()
        for ((pkg, label) in installedMap) {
            if (!dbPkgSet.contains(pkg)) {
                val detectedCat = autoDetectCategory(pkg, label)
                newRestrictions.add(
                    AppRestriction(
                        packageName = pkg,
                        appName = label,
                        isBlocked = false,
                        category = detectedCat
                    )
                )
            }
        }

        if (newRestrictions.isNotEmpty()) {
            dao.insertAppRestrictions(newRestrictions)
        }
    }

    // Helper to get app info and drawables on IO dispatcher (Leanback TV activities prioritized)
    suspend fun getInstalledAppDetails(): List<AppDetail> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val mainApps = pm.queryIntentActivities(mainIntent, 0)

        val tvIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val tvApps = pm.queryIntentActivities(tvIntent, 0)

        val fallbackIcon = pm.defaultActivityIcon
        val appDetailsMap = mutableMapOf<String, AppDetail>()
        // Iterate mainApps first so Leanback TV launcher icons/activities overwrite mobile entries
        for (info in mainApps + tvApps) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg != selfPkg) {
                val label = try {
                    info.loadLabel(pm).toString().ifBlank { pkg }
                } catch (_: Exception) {
                    pkg
                }
                val icon = try {
                    info.loadIcon(pm) ?: fallbackIcon
                } catch (_: Throwable) {
                    fallbackIcon
                }
                appDetailsMap[pkg] = AppDetail(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    activityName = info.activityInfo.name
                )
            }
        }
        appDetailsMap.values.sortedBy { it.appName.lowercase(Locale.ROOT) }
    }
}

data class AppDetail(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val activityName: String
)

data class DecodedBackup(
    val settings: ParentalSettings,
    val restrictions: List<AppRestriction>,
    val choreRewards: List<ChoreReward>? = null,
    val kidProfiles: List<KidProfile>? = null
)

/**
 * Pure JSON codec using Android SDK org.json so family setups can be backed up
 * and restored locally via Storage Access Framework without extra dependencies.
 */
object BackupJsonCodec {
    private const val SCHEMA_VERSION = 5

    fun encode(
        settings: ParentalSettings,
        restrictions: List<AppRestriction>,
        choreRewards: List<ChoreReward> = emptyList(),
        kidProfiles: List<KidProfile> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("app", "MinimalTVLauncher")
        root.put("exportedAtMs", System.currentTimeMillis())

        val s = JSONObject().apply {
            put("profileName", settings.profileName)
            put("pin", settings.pin)
            put("dailyLimitMinutes", settings.dailyLimitMinutes)
            put("weekendDailyLimitEnabled", settings.weekendDailyLimitEnabled)
            put("weekendDailyLimitMinutes", settings.weekendDailyLimitMinutes)
            put("bedtimeEnabled", settings.bedtimeEnabled)
            put("bedtimeStartHour", settings.bedtimeStartHour)
            put("bedtimeStartMinute", settings.bedtimeStartMinute)
            put("bedtimeEndHour", settings.bedtimeEndHour)
            put("bedtimeEndMinute", settings.bedtimeEndMinute)
            put("weekendBedtimeEnabled", settings.weekendBedtimeEnabled)
            put("weekendBedtimeStartHour", settings.weekendBedtimeStartHour)
            put("weekendBedtimeEndHour", settings.weekendBedtimeEndHour)
            put("parentAutoLockMinutes", settings.parentAutoLockMinutes)
            put("securityQuestion", settings.securityQuestion)
            put("securityAnswerHash", settings.securityAnswerHash)
            put("themeMode", settings.themeMode)
            put("accentTheme", settings.accentTheme)
            put("wallpaperPreset", settings.wallpaperPreset)
            put("gridDensity", settings.gridDensity)
            put("appSortOrder", settings.appSortOrder)
            put("use24HourClock", settings.use24HourClock)
            put("isHomeworkMode", settings.isHomeworkMode)
            put("bedtimeCustomMessage", settings.bedtimeCustomMessage)
            put("morningAlarmLockEnabled", settings.morningAlarmLockEnabled)
            put("morningAlarmHour", settings.morningAlarmHour)
            put("morningAlarmMinute", settings.morningAlarmMinute)
            put("morningAlarmCustomMessage", settings.morningAlarmCustomMessage)
            put("bedtimeWindDownEnabled", settings.bedtimeWindDownEnabled)
            put("bedtimeWindDownMinutes", settings.bedtimeWindDownMinutes)
            put("homeLayoutMode", settings.homeLayoutMode)
            put("showRecentlyUsedRow", settings.showRecentlyUsedRow)
            put("ambientClockEnabled", settings.ambientClockEnabled)
            put("ambientIdleMinutes", settings.ambientIdleMinutes)
            put("ambientFamilyMessage", settings.ambientFamilyMessage)
            put("ambientBurnInDriftEnabled", settings.ambientBurnInDriftEnabled)
            put("ambientNightDimEnabled", settings.ambientNightDimEnabled)
            put("ambientMorningMessage", settings.ambientMorningMessage)
            put("ambientAfternoonMessage", settings.ambientAfternoonMessage)
            put("ambientEveningMessage", settings.ambientEveningMessage)
        }
        root.put("settings", s)

        val arr = JSONArray()
        restrictions.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("packageName", item.packageName)
                    put("appName", item.appName)
                    put("isBlocked", item.isBlocked)
                    put("isPinned", item.isPinned)
                    put("category", item.category)
                    put("dailyLimitMinutes", item.dailyLimitMinutes)
                }
            )
        }
        root.put("appRules", arr)

        val choresArr = JSONArray()
        choreRewards.forEach { chore ->
            choresArr.put(
                JSONObject().apply {
                    put("title", chore.title)
                    put("bonusMinutes", chore.bonusMinutes)
                    put("profileId", chore.profileId)
                }
            )
        }
        root.put("choreRewards", choresArr)

        val profilesArr = JSONArray()
        kidProfiles.forEach { profile ->
            profilesArr.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("avatarColorKey", profile.avatarColorKey)
                    put("dailyLimitMinutes", profile.dailyLimitMinutes)
                    put("weekendDailyLimitEnabled", profile.weekendDailyLimitEnabled)
                    put("weekendDailyLimitMinutes", profile.weekendDailyLimitMinutes)
                    put("bedtimeEnabled", profile.bedtimeEnabled)
                    put("bedtimeStartHour", profile.bedtimeStartHour)
                    put("bedtimeEndHour", profile.bedtimeEndHour)
                    put("weekendBedtimeEnabled", profile.weekendBedtimeEnabled)
                    put("weekendBedtimeStartHour", profile.weekendBedtimeStartHour)
                    put("weekendBedtimeEndHour", profile.weekendBedtimeEndHour)
                    put("isActive", profile.isActive)
                    put("blockedPackagesCsv", profile.blockedPackagesCsv)
                }
            )
        }
        root.put("kidProfiles", profilesArr)
        return root.toString(2)
    }

    fun decode(
        json: String,
        currentSettings: ParentalSettings,
        currentRestrictions: List<AppRestriction>
    ): DecodedBackup {
        val root = JSONObject(json)
        val appMarker = root.optString("app", "")
        if (appMarker != "MinimalTVLauncher") {
            throw IllegalArgumentException("Unrecognized backup file format")
        }
        val version = root.optInt("schemaVersion", -1)
        if (version < 1 || version > SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup schema version: $version")
        }

        val s = root.getJSONObject("settings")
        val rawPin = s.optString("pin", currentSettings.pin).trim()
        val safePin = if (rawPin.length == 4 && rawPin.all { it.isDigit() }) rawPin else currentSettings.pin
        val rawThemeMode = s.optString("themeMode", currentSettings.themeMode).uppercase(Locale.ROOT)
        val safeThemeMode = if (rawThemeMode == "LIGHT") "LIGHT" else "DARK"
        val rawAccent = s.optString("accentTheme", currentSettings.accentTheme).uppercase(Locale.ROOT)
        val safeAccent = if (rawAccent in listOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE")) rawAccent else "INDIGO"
        val rawWallpaper = s.optString("wallpaperPreset", currentSettings.wallpaperPreset).uppercase(Locale.ROOT)
        val safeWallpaper = if (rawWallpaper in listOf("MINIMAL", "TWILIGHT", "OCEAN_GLOW", "FOREST_NIGHT")) rawWallpaper else "MINIMAL"
        val rawDensity = s.optString("gridDensity", currentSettings.gridDensity).uppercase(Locale.ROOT)
        val safeDensity = if (rawDensity in listOf("COMPACT", "COMFORTABLE", "LARGE")) rawDensity else "COMFORTABLE"
        val rawSort = s.optString("appSortOrder", currentSettings.appSortOrder).uppercase(Locale.ROOT)
        val safeSort = if (rawSort == "MOST_USED") "MOST_USED" else "AZ"
        val rawLayout = s.optString("homeLayoutMode", currentSettings.homeLayoutMode).uppercase(Locale.ROOT)
        val safeLayout = if (rawLayout == "GRID") "GRID" else "ROWS"

        val mergedSettings = currentSettings.copy(
            profileName = s.optString("profileName", currentSettings.profileName).take(40),
            pin = safePin,
            dailyLimitMinutes = s.optInt("dailyLimitMinutes", currentSettings.dailyLimitMinutes).coerceIn(0, 720),
            weekendDailyLimitEnabled = s.optBoolean("weekendDailyLimitEnabled", currentSettings.weekendDailyLimitEnabled),
            weekendDailyLimitMinutes = s.optInt("weekendDailyLimitMinutes", currentSettings.weekendDailyLimitMinutes).coerceIn(0, 720),
            bedtimeEnabled = s.optBoolean("bedtimeEnabled", currentSettings.bedtimeEnabled),
            bedtimeStartHour = s.optInt("bedtimeStartHour", currentSettings.bedtimeStartHour).coerceIn(0, 23),
            bedtimeStartMinute = s.optInt("bedtimeStartMinute", currentSettings.bedtimeStartMinute).coerceIn(0, 59),
            bedtimeEndHour = s.optInt("bedtimeEndHour", currentSettings.bedtimeEndHour).coerceIn(0, 23),
            bedtimeEndMinute = s.optInt("bedtimeEndMinute", currentSettings.bedtimeEndMinute).coerceIn(0, 59),
            weekendBedtimeEnabled = s.optBoolean("weekendBedtimeEnabled", currentSettings.weekendBedtimeEnabled),
            weekendBedtimeStartHour = s.optInt("weekendBedtimeStartHour", currentSettings.weekendBedtimeStartHour).coerceIn(0, 23),
            weekendBedtimeEndHour = s.optInt("weekendBedtimeEndHour", currentSettings.weekendBedtimeEndHour).coerceIn(0, 23),
            parentAutoLockMinutes = s.optInt("parentAutoLockMinutes", currentSettings.parentAutoLockMinutes).coerceIn(0, 120),
            securityQuestion = s.optString("securityQuestion", currentSettings.securityQuestion),
            securityAnswerHash = s.optString("securityAnswerHash", currentSettings.securityAnswerHash),
            themeMode = safeThemeMode,
            accentTheme = safeAccent,
            wallpaperPreset = safeWallpaper,
            gridDensity = safeDensity,
            appSortOrder = safeSort,
            use24HourClock = s.optBoolean("use24HourClock", currentSettings.use24HourClock),
            isHomeworkMode = s.optBoolean("isHomeworkMode", currentSettings.isHomeworkMode),
            bedtimeCustomMessage = s.optString("bedtimeCustomMessage", currentSettings.bedtimeCustomMessage),
            morningAlarmLockEnabled = s.optBoolean("morningAlarmLockEnabled", currentSettings.morningAlarmLockEnabled),
            morningAlarmHour = s.optInt("morningAlarmHour", currentSettings.morningAlarmHour).coerceIn(0, 23),
            morningAlarmMinute = s.optInt("morningAlarmMinute", currentSettings.morningAlarmMinute).coerceIn(0, 59),
            morningAlarmCustomMessage = s.optString("morningAlarmCustomMessage", currentSettings.morningAlarmCustomMessage),
            bedtimeWindDownEnabled = s.optBoolean("bedtimeWindDownEnabled", currentSettings.bedtimeWindDownEnabled),
            bedtimeWindDownMinutes = s.optInt("bedtimeWindDownMinutes", currentSettings.bedtimeWindDownMinutes).coerceIn(5, 60),
            homeLayoutMode = safeLayout,
            showRecentlyUsedRow = s.optBoolean("showRecentlyUsedRow", currentSettings.showRecentlyUsedRow),
            ambientClockEnabled = s.optBoolean("ambientClockEnabled", currentSettings.ambientClockEnabled),
            ambientIdleMinutes = s.optInt("ambientIdleMinutes", currentSettings.ambientIdleMinutes).coerceIn(0, 60),
            ambientFamilyMessage = s.optString("ambientFamilyMessage", currentSettings.ambientFamilyMessage).take(160),
            ambientBurnInDriftEnabled = s.optBoolean("ambientBurnInDriftEnabled", currentSettings.ambientBurnInDriftEnabled),
            ambientNightDimEnabled = s.optBoolean("ambientNightDimEnabled", currentSettings.ambientNightDimEnabled),
            ambientMorningMessage = s.optString("ambientMorningMessage", currentSettings.ambientMorningMessage).take(160),
            ambientAfternoonMessage = s.optString("ambientAfternoonMessage", currentSettings.ambientAfternoonMessage).take(160),
            ambientEveningMessage = s.optString("ambientEveningMessage", currentSettings.ambientEveningMessage).take(160),
            hasCompletedOnboarding = true
        )

        val existingMap = currentRestrictions.associateBy { it.packageName }
        val allowedCategories = setOf("Games", "Educational", "Streaming", "Productivity", "Other")
        val updatedRules = mutableListOf<AppRestriction>()
        val rulesArr = root.optJSONArray("appRules")
        if (rulesArr != null) {
            for (i in 0 until rulesArr.length()) {
                val obj = rulesArr.optJSONObject(i) ?: continue
                val pkg = obj.optString("packageName", "").trim()
                if (pkg.isEmpty()) continue
                val existing = existingMap[pkg]
                val rawCat = obj.optString("category", existing?.category ?: "Other")
                val safeCat = if (rawCat in allowedCategories) rawCat else "Other"
                updatedRules.add(
                    AppRestriction(
                        packageName = pkg,
                        appName = existing?.appName ?: obj.optString("appName", pkg),
                        isBlocked = obj.optBoolean("isBlocked", existing?.isBlocked ?: false),
                        launchCount = existing?.launchCount ?: 0,
                        category = safeCat,
                        isPinned = obj.optBoolean("isPinned", existing?.isPinned ?: false),
                        dailyLimitMinutes = obj.optInt("dailyLimitMinutes", existing?.dailyLimitMinutes ?: 0).coerceIn(0, 480),
                        usageTodayMs = existing?.usageTodayMs ?: 0L,
                        lastUsageDate = existing?.lastUsageDate ?: ""
                    )
                )
            }
        }

        val decodedChores: List<ChoreReward>? = if (root.has("choreRewards")) {
            val choresArr = root.optJSONArray("choreRewards")
            val list = mutableListOf<ChoreReward>()
            if (choresArr != null) {
                for (i in 0 until choresArr.length()) {
                    val obj = choresArr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim().take(60)
                    if (title.isEmpty()) continue
                    list.add(
                        ChoreReward(
                            title = title,
                            bonusMinutes = obj.optInt("bonusMinutes", 15).coerceIn(5, 120),
                            profileId = obj.optInt("profileId", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
            list
        } else {
            null
        }

        val allowedAvatarColors = setOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE")
        val decodedProfiles: List<KidProfile>? = if (root.has("kidProfiles")) {
            val profArr = root.optJSONArray("kidProfiles")
            val list = mutableListOf<KidProfile>()
            if (profArr != null) {
                for (i in 0 until profArr.length()) {
                    val obj = profArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim().take(32)
                    if (name.isEmpty()) continue
                    val rawColor = obj.optString("avatarColorKey", "INDIGO").uppercase(Locale.ROOT)
                    val safeColor = if (rawColor in allowedAvatarColors) rawColor else "INDIGO"
                    list.add(
                        KidProfile(
                            id = obj.optInt("id", 0).coerceAtLeast(0),
                            name = name,
                            avatarColorKey = safeColor,
                            dailyLimitMinutes = obj.optInt("dailyLimitMinutes", 60).coerceIn(0, 720),
                            weekendDailyLimitEnabled = obj.optBoolean("weekendDailyLimitEnabled", false),
                            weekendDailyLimitMinutes = obj.optInt("weekendDailyLimitMinutes", 120).coerceIn(0, 720),
                            bedtimeEnabled = obj.optBoolean("bedtimeEnabled", true),
                            bedtimeStartHour = obj.optInt("bedtimeStartHour", 21).coerceIn(0, 23),
                            bedtimeEndHour = obj.optInt("bedtimeEndHour", 6).coerceIn(0, 23),
                            weekendBedtimeEnabled = obj.optBoolean("weekendBedtimeEnabled", false),
                            weekendBedtimeStartHour = obj.optInt("weekendBedtimeStartHour", 22).coerceIn(0, 23),
                            weekendBedtimeEndHour = obj.optInt("weekendBedtimeEndHour", 8).coerceIn(0, 23),
                            isActive = obj.optBoolean("isActive", false),
                            blockedPackagesCsv = encodeBlockedPackages(
                                parseBlockedPackages(obj.optString("blockedPackagesCsv", ""))
                            )
                        )
                    )
                }
            }
            list
        } else {
            null
        }

        return DecodedBackup(
            settings = mergedSettings,
            restrictions = updatedRules,
            choreRewards = decodedChores,
            kidProfiles = decodedProfiles
        )
    }
}

/**
 * Formats 7-day screen time, per-app usage today, and top launch counts into
 * portable CSV or human-readable plain-text reports for parents.
 */
object UsageReportExporter {
    fun formatCsv(
        profileName: String,
        dailyLimitMinutes: Int,
        todayDateKey: String,
        usageTodayMs: Long,
        weeklyUsage: List<DailyUsageRecord>,
        restrictions: List<AppRestriction>,
        recentLogs: List<LaunchLog>,
        calendar: java.util.Calendar = java.util.Calendar.getInstance()
    ): String {
        val sb = StringBuilder()
        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val usageMap = weeklyUsage.associateBy { it.dateKey }

        sb.appendLine("Section,DateOrApp,CategoryOrInfo,MinutesOrLaunches,DailyLimitMinutes")
        for (offset in 6 downTo 0) {
            val dayCal = (calendar.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, -offset)
            }
            val key = keyFormat.format(dayCal.time)
            val ms = if (offset == 0) usageTodayMs else (usageMap[key]?.usageMs ?: 0L)
            val mins = (ms / 60_000L).toInt().coerceAtLeast(0)
            sb.appendLine("DailyScreenTime,$key,${escapeCsv(profileName)},$mins,$dailyLimitMinutes")
        }

        val todayApps = restrictions
            .filter { it.lastUsageDate == todayDateKey && it.usageTodayMs > 0L }
            .sortedByDescending { it.usageTodayMs }
        todayApps.forEach { app ->
            val mins = (app.usageTodayMs / 60_000L).toInt().coerceAtLeast(0)
            sb.appendLine(
                "TodayAppUsage,${escapeCsv(app.appName)},${escapeCsv(app.category)},$mins,${app.dailyLimitMinutes}"
            )
        }

        val topLaunches = recentLogs.groupBy { it.appName }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(10)
        topLaunches.forEach { (appName, count) ->
            sb.appendLine("RecentLaunches,${escapeCsv(appName)},LaunchCount,$count,")
        }

        return sb.toString()
    }

    data class UsageReportLabels(
        val title: String = "Minimal TV Launcher - Weekly Screen Time Report",
        val defaultProfile: String = "Family",
        val unlimited: String = "Unlimited",
        val formatLimitPerDay: (Int) -> String = { "${it}m/day" },
        val formatMetaLine: (String, String, String) -> String = { p, d, l -> "Profile: $p | Date: $d | Limit: $l" },
        val formatTotalsLine: (Int, Int, Int) -> String = { today, total, avg -> "Today: ${today}m | 7-Day Total: ${total}m | Daily Avg: ${avg}m" },
        val last7DaysHeader: String = "Last 7 Days:",
        val formatDayMins: (String, Int) -> String = { date, mins -> "  - $date: ${mins}m" },
        val todayAppsHeader: String = "Today's App Usage:",
        val formatAppUsage: (String, Int) -> String = { name, mins -> "  - $name: ${mins}m" },
        val formatAppUsageWithLimit: (String, Int, Int) -> String = { name, mins, limit -> "  - $name: ${mins}m / ${limit}m limit" },
        val mostLaunchedHeader: String = "Most Launched Apps:",
        val formatLaunchLine: (String, Int) -> String = { name, count -> "  - $name: $count launch(es)" }
    )

    fun formatPlainTextSummary(
        profileName: String,
        dailyLimitMinutes: Int,
        todayDateKey: String,
        usageTodayMs: Long,
        weeklyUsage: List<DailyUsageRecord>,
        restrictions: List<AppRestriction>,
        recentLogs: List<LaunchLog>,
        calendar: java.util.Calendar = java.util.Calendar.getInstance(),
        labels: UsageReportLabels = UsageReportLabels()
    ): String {
        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val usageMap = weeklyUsage.associateBy { it.dateKey }
        val dailyEntries = mutableListOf<Pair<String, Int>>()
        for (offset in 6 downTo 0) {
            val dayCal = (calendar.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, -offset)
            }
            val key = keyFormat.format(dayCal.time)
            val ms = if (offset == 0) usageTodayMs else (usageMap[key]?.usageMs ?: 0L)
            dailyEntries.add(key to (ms / 60_000L).toInt().coerceAtLeast(0))
        }
        val totalMins = dailyEntries.sumOf { it.second }
        val avgMins = totalMins / 7
        val todayMins = (usageTodayMs / 60_000L).toInt().coerceAtLeast(0)
        val limitText = if (dailyLimitMinutes > 0) labels.formatLimitPerDay(dailyLimitMinutes) else labels.unlimited

        val sb = StringBuilder()
        sb.appendLine(labels.title)
        sb.appendLine(labels.formatMetaLine(profileName.ifBlank { labels.defaultProfile }, todayDateKey, limitText))
        sb.appendLine(labels.formatTotalsLine(todayMins, totalMins, avgMins))
        sb.appendLine()
        sb.appendLine(labels.last7DaysHeader)
        dailyEntries.forEach { (dateKey, mins) ->
            sb.appendLine(labels.formatDayMins(dateKey, mins))
        }

        val todayApps = restrictions
            .filter { it.lastUsageDate == todayDateKey && it.usageTodayMs > 0L }
            .sortedByDescending { it.usageTodayMs }
        if (todayApps.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(labels.todayAppsHeader)
            todayApps.forEach { app ->
                val mins = (app.usageTodayMs / 60_000L).toInt().coerceAtLeast(0)
                val line = if (app.dailyLimitMinutes > 0) {
                    labels.formatAppUsageWithLimit(app.appName, mins, app.dailyLimitMinutes)
                } else {
                    labels.formatAppUsage(app.appName, mins)
                }
                sb.appendLine(line)
            }
        }

        val topApps = recentLogs.groupBy { it.appName }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
        if (topApps.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(labels.mostLaunchedHeader)
            topApps.forEach { (name, count) ->
                sb.appendLine(labels.formatLaunchLine(name, count))
            }
        }

        return sb.toString().trimEnd()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
