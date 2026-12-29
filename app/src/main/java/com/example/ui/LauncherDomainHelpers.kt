package com.example.ui

import android.graphics.drawable.Drawable
import com.example.data.ChoreReward
import com.example.data.DailyUsageRecord
import com.example.data.LaunchLog
import com.example.data.ParentalSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class WindDownState(
    val isActive: Boolean,
    val minutesRemaining: Int,
    val dimAlpha: Float
)

data class DailyRoutineSummary(
    val choresCompletedToday: Int = 0,
    val totalChores: Int = 0,
    val balancedViewingStreakDays: Int = 0
)

fun computeWindDownState(
    settings: ParentalSettings,
    upcomingWindow: BedtimeWindow,
    isBedtimeNow: Boolean,
    isLocked: Boolean,
    isBypassed: Boolean,
    calendar: Calendar = Calendar.getInstance()
): WindDownState {
    if (!settings.bedtimeEnabled || !settings.bedtimeWindDownEnabled || isBedtimeNow || isLocked || isBypassed) {
        return WindDownState(isActive = false, minutesRemaining = -1, dimAlpha = 0f)
    }
    val leadMinutes = settings.bedtimeWindDownMinutes.coerceIn(5, 60)
    val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val startMinutes = upcomingWindow.startHour * 60 + upcomingWindow.startMinute
    val minutesUntilBedtime = if (startMinutes >= currentMinutes) {
        startMinutes - currentMinutes
    } else {
        (24 * 60 - currentMinutes) + startMinutes
    }
    if (minutesUntilBedtime !in 1..leadMinutes) {
        return WindDownState(isActive = false, minutesRemaining = -1, dimAlpha = 0f)
    }
    // Progressive warm dimming from 0.08f at start of wind-down up to 0.42f right before bedtime
    val progress = ((leadMinutes - minutesUntilBedtime).toFloat() / leadMinutes.toFloat()).coerceIn(0f, 1f)
    val alpha = 0.08f + (0.34f * progress)
    return WindDownState(isActive = true, minutesRemaining = minutesUntilBedtime, dimAlpha = alpha)
}

fun computeRecentlyUsedApps(
    apps: List<LauncherAppItem>,
    logs: List<LaunchLog>,
    isBypassed: Boolean,
    isHomeworkMode: Boolean,
    maxItems: Int = 6
): List<LauncherAppItem> {
    if (logs.isEmpty() || apps.isEmpty()) return emptyList()
    val appByPkg = apps.associateBy { it.packageName }
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<LauncherAppItem>()
    for (log in logs) {
        if (!seen.add(log.packageName)) continue
        val app = appByPkg[log.packageName] ?: continue
        val allowedByBlock = isBypassed || !app.isBlocked
        val allowedByHomework = !isHomeworkMode || isBypassed || app.category.equals("Educational", ignoreCase = true)
        if (allowedByBlock && allowedByHomework) {
            result.add(app)
            if (result.size >= maxItems) break
        }
    }
    return result
}

/**
 * Computes today's chore completion progress and consecutive balanced-viewing streak days
 * (days where screen time stayed within the child's daily limit, walking back up to 7 days).
 */
fun computeDailyRoutineSummary(
    chores: List<ChoreReward>,
    todayDateKey: String,
    weeklyUsage: List<DailyUsageRecord>,
    dailyLimitMinutes: Int,
    todayUsageMs: Long,
    calendar: Calendar = Calendar.getInstance()
): DailyRoutineSummary {
    val completedToday = chores.count { it.lastAwardedDate == todayDateKey }
    val totalChores = chores.size

    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val usageByDate = weeklyUsage.associateBy { it.dateKey }
    val limitMs = dailyLimitMinutes * 60_000L

    var streak = 0
    for (offset in 0..6) {
        val dayCal = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -offset)
        }
        val key = keyFormat.format(dayCal.time)
        if (offset == 0) {
            val withinLimit = limitMs <= 0L || todayUsageMs <= limitMs
            val hasActivity = todayUsageMs > 0L || completedToday > 0 || usageByDate.containsKey(key)
            if (withinLimit && hasActivity) {
                streak += 1
            } else if (!withinLimit) {
                // Exceeded limit today -> streak resets to 0
                break
            } else {
                // Fresh start of day with no usage yet -> still check yesterday's active streak
                continue
            }
        } else {
            val record = usageByDate[key] ?: break
            val withinLimit = limitMs <= 0L || record.usageMs <= limitMs
            if (withinLimit) {
                streak += 1
            } else {
                break
            }
        }
    }

    return DailyRoutineSummary(
        choresCompletedToday = completedToday,
        totalChores = totalChores,
        balancedViewingStreakDays = streak
    )
}

/**
 * Returns chores visible to the given child profile (shared chores with profileId == 0
 * plus chores specifically assigned to activeProfileId).
 */
fun filterChoresForProfile(chores: List<ChoreReward>, activeProfileId: Int): List<ChoreReward> {
    if (activeProfileId <= 0) return chores
    return chores.filter { it.profileId == 0 || it.profileId == activeProfileId }
}

enum class AmbientNoteSlot {
    MORNING,
    AFTERNOON,
    EVENING,
    DEFAULT
}

data class ScheduledAmbientNote(
    val slot: AmbientNoteSlot,
    val message: String
)

/**
 * Picks the time-of-day scheduled family note (Morning 5-11, Afternoon 12-17, Evening 18-4),
 * falling back to the general ambient family message when no slot-specific note is configured.
 */
fun resolveScheduledAmbientMessage(
    settings: ParentalSettings,
    calendar: Calendar = Calendar.getInstance()
): ScheduledAmbientNote {
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    return when {
        hour in 5..11 && settings.ambientMorningMessage.isNotBlank() ->
            ScheduledAmbientNote(AmbientNoteSlot.MORNING, settings.ambientMorningMessage)
        hour in 12..17 && settings.ambientAfternoonMessage.isNotBlank() ->
            ScheduledAmbientNote(AmbientNoteSlot.AFTERNOON, settings.ambientAfternoonMessage)
        (hour >= 18 || hour < 5) && settings.ambientEveningMessage.isNotBlank() ->
            ScheduledAmbientNote(AmbientNoteSlot.EVENING, settings.ambientEveningMessage)
        else ->
            ScheduledAmbientNote(AmbientNoteSlot.DEFAULT, settings.ambientFamilyMessage)
    }
}

/**
 * Enables ultra-dim warm night palette on the ambient clock during bedtime or 8 PM - 6 AM.
 */
fun isAmbientNightDimActive(
    settings: ParentalSettings,
    isBedtimeNow: Boolean,
    calendar: Calendar = Calendar.getInstance()
): Boolean {
    if (!settings.ambientNightDimEnabled) return false
    if (isBedtimeNow) return true
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    return hour >= 20 || hour < 6
}

/**
 * Gentle orbital pixel-drift offset (in dp) across a 12-step cycle to prevent OLED burn-in.
 */
fun computeBurnInDriftOffset(step: Int): Pair<Float, Float> {
    val normalized = ((step % 12) + 12) % 12
    val offsets = arrayOf(
        0f to 0f,
        8f to -5f,
        14f to 0f,
        10f to 7f,
        2f to 10f,
        -7f to 8f,
        -14f to 2f,
        -12f to -6f,
        -5f to -10f,
        4f to -8f,
        11f to -3f,
        -2f to 4f
    )
    return offsets[normalized]
}

fun isPauseActive(settings: ParentalSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!settings.isTvPaused) return false
    if (settings.pauseUntilTimestampMs <= 0L) return true
    return nowMs < settings.pauseUntilTimestampMs
}

fun getPauseRemainingMs(settings: ParentalSettings, nowMs: Long = System.currentTimeMillis()): Long {
    if (!settings.isTvPaused || settings.pauseUntilTimestampMs <= 0L) return -1L
    return (settings.pauseUntilTimestampMs - nowMs).coerceAtLeast(0L)
}

enum class LockReason {
    NONE,
    PAUSED,
    SCREENTIME,
    BEDTIME,
    MORNING_ALARM
}

data class BedtimeWindow(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val isWeekendSchedule: Boolean
)

data class LauncherAppItem(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val activityName: String,
    val isBlocked: Boolean,
    val category: String = "Other",
    val isPinned: Boolean = false,
    val launchCount: Int = 0,
    val dailyLimitMinutes: Int = 0,
    val usageTodayMs: Long = 0L
) {
    val isDailyLimitReached: Boolean
        get() = dailyLimitMinutes > 0 && usageTodayMs >= dailyLimitMinutes * 60_000L

    val remainingAppMinutes: Int
        get() = if (dailyLimitMinutes <= 0) {
            -1
        } else {
            val remMs = (dailyLimitMinutes * 60_000L - usageTodayMs).coerceAtLeast(0L)
            ((remMs + 59_999L) / 60_000L).toInt()
        }
}
