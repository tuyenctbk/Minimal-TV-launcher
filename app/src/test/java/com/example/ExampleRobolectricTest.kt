package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.LauncherDatabase
import com.example.data.LauncherRepository
import com.example.data.ParentalSettings
import com.example.data.SecurityUtils
import com.example.ui.LauncherViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Minimal TV Launcher", appName)
  }

  @Test
  fun `verify tv_banner resource exists and loads`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val drawable = ContextCompat.getDrawable(context, R.drawable.tv_banner)
    assertNotNull("tv_banner drawable should be non-null", drawable)
    assertTrue("tv_banner intrinsic width > 0", drawable!!.intrinsicWidth > 0)
    assertTrue("tv_banner intrinsic height > 0", drawable.intrinsicHeight > 0)
  }

  @Test
  fun `verify launcher icon resource exists and loads`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val icon = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
    assertNotNull("ic_launcher drawable should be non-null", icon)
  }

  @Test
  fun `verify isMonitoringTool metadata flag is declared`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appInfo = context.packageManager.getApplicationInfo(
      context.packageName,
      PackageManager.GET_META_DATA
    )
    assertEquals("child_monitoring", appInfo.metaData?.getString("isMonitoringTool"))
  }

  @Test
  fun `verify onboarding strings and prompt cooldown defaults`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(context.getString(R.string.onboarding_welcome_title).isNotBlank())
    assertTrue(context.getString(R.string.onboarding_disclosure_title).isNotBlank())
    val defaults = ParentalSettings()
    assertFalse(defaults.hasCompletedOnboarding)
    assertTrue(defaults.nextPromptLaunchThreshold >= LauncherRepository.INITIAL_PROMPT_LAUNCH_THRESHOLD)
    assertTrue(defaults.bedtimeEnabled)
    assertFalse(defaults.weekendBedtimeEnabled)
    assertEquals(15, defaults.parentAutoLockMinutes)
  }

  @Test
  fun `verify salted security answer hashing and verification`() {
    val hash1 = SecurityUtils.hashAnswer("  Toy Story  ")
    val hash2 = SecurityUtils.hashAnswer("toy story")
    assertTrue(hash1.contains(":"))
    assertNotEquals("Salted hashes must be unique per invocation", hash1, hash2)
    assertTrue(SecurityUtils.verifyAnswer("TOY STORY", hash1))
    assertTrue(SecurityUtils.verifyAnswer(" toy story ", hash2))
    assertFalse(SecurityUtils.verifyAnswer("Finding Nemo", hash1))
    assertFalse(SecurityUtils.verifyAnswer("", hash1))
    assertFalse(SecurityUtils.verifyAnswer("toy story", "malformed_hash"))
  }

  @Test
  fun `verify bedtime toggle and weekday vs weekend schedules`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = LauncherDatabase.getInstance(context)
    val repo = LauncherRepository(context, db.launcherDao())
    val vm = LauncherViewModel(repo)

    val pausedSettings = ParentalSettings(
      bedtimeEnabled = false,
      bedtimeStartHour = 21,
      bedtimeEndHour = 6
    )
    val lateNight = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.WEDNESDAY)
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 0)
    }
    assertFalse("Bedtime must never lock when disabled", vm.isBedtimeActive(pausedSettings, lateNight))

    val weekendSettings = ParentalSettings(
      bedtimeEnabled = true,
      bedtimeStartHour = 21,
      bedtimeEndHour = 6,
      weekendBedtimeEnabled = true,
      weekendBedtimeStartHour = 22,
      weekendBedtimeEndHour = 8
    )

    // Friday 9:30 PM uses weekend start (10 PM) -> not yet bedtime
    val friday2130 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
      set(Calendar.HOUR_OF_DAY, 21)
      set(Calendar.MINUTE, 30)
    }
    assertFalse(vm.isBedtimeActive(weekendSettings, friday2130))

    // Friday 10:15 PM -> active weekend bedtime
    val friday2215 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
      set(Calendar.HOUR_OF_DAY, 22)
      set(Calendar.MINUTE, 15)
    }
    assertTrue(vm.isBedtimeActive(weekendSettings, friday2215))

    // Saturday 7:00 AM -> still inside Friday night's weekend bedtime (until 8 AM)
    val saturday0700 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY)
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 0)
    }
    assertTrue(vm.isBedtimeActive(weekendSettings, saturday0700))

    // Sunday 9:30 PM -> school night (weekday 9 PM start) -> active
    val sunday2130 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
      set(Calendar.HOUR_OF_DAY, 21)
      set(Calendar.MINUTE, 30)
    }
    assertTrue(vm.isBedtimeActive(weekendSettings, sunday2130))

    // Monday 6:30 AM -> after Sunday weekday end (6 AM) -> not active
    val monday0630 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
      set(Calendar.HOUR_OF_DAY, 6)
      set(Calendar.MINUTE, 30)
    }
    assertFalse(vm.isBedtimeActive(weekendSettings, monday0630))
  }

  @Test
  fun `verify effective daily limit for weekday vs weekend and display defaults`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = LauncherDatabase.getInstance(context)
    val repo = LauncherRepository(context, db.launcherDao())
    val vm = LauncherViewModel(repo)

    val defaults = ParentalSettings()
    assertFalse(defaults.weekendDailyLimitEnabled)
    assertEquals(120, defaults.weekendDailyLimitMinutes)
    assertEquals("COMFORTABLE", defaults.gridDensity)
    assertEquals("AZ", defaults.appSortOrder)
    assertFalse(defaults.use24HourClock)

    val wednesday = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, Calendar.WEDNESDAY) }
    val saturday = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY) }
    val sunday = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY) }

    // Weekend toggle disabled -> weekday limit applies every day
    val disabledWeekend = ParentalSettings(
      dailyLimitMinutes = 60,
      weekendDailyLimitEnabled = false,
      weekendDailyLimitMinutes = 150
    )
    assertEquals(60, vm.getEffectiveDailyLimitMinutes(disabledWeekend, wednesday))
    assertEquals(60, vm.getEffectiveDailyLimitMinutes(disabledWeekend, saturday))
    assertEquals(60, vm.getEffectiveDailyLimitMinutes(disabledWeekend, sunday))

    // Weekend toggle enabled -> Saturday & Sunday use weekendDailyLimitMinutes
    val enabledWeekend = disabledWeekend.copy(weekendDailyLimitEnabled = true)
    assertEquals(60, vm.getEffectiveDailyLimitMinutes(enabledWeekend, wednesday))
    assertEquals(150, vm.getEffectiveDailyLimitMinutes(enabledWeekend, saturday))
    assertEquals(150, vm.getEffectiveDailyLimitMinutes(enabledWeekend, sunday))

    val record = com.example.data.DailyUsageRecord(dateKey = "2026-12-28", usageMs = 1_800_000L)
    assertEquals("2026-12-28", record.dateKey)
    assertEquals(1_800_000L, record.usageMs)
  }

  @Test
  fun `verify sprint 4 defaults, wallpaper drawables, and accent theme presets`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val defaults = ParentalSettings()
    assertFalse(defaults.isTvPaused)
    assertEquals("INDIGO", defaults.accentTheme)
    assertEquals("MINIMAL", defaults.wallpaperPreset)

    val rule = com.example.data.AppRestriction(packageName = "com.test.app", appName = "Test App")
    assertEquals(0, rule.dailyLimitMinutes)
    assertEquals(0L, rule.usageTodayMs)
    assertEquals("", rule.lastUsageDate)

    // Verify ambient wallpaper resources exist and load
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_wallpaper_twilight))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_wallpaper_ocean))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_wallpaper_forest))

    // Verify accent theme resolution falls back safely to INDIGO
    assertEquals("OCEAN", com.example.ui.theme.resolveAccentThemePalette("ocean").key)
    assertEquals("INDIGO", com.example.ui.theme.resolveAccentThemePalette("UNKNOWN").key)
  }

  @Test
  fun `verify backup json export import round trip and malformed rejection`() {
    val originalSettings = ParentalSettings(
      profileName = "Kids Room",
      pin = "4321",
      dailyLimitMinutes = 90,
      weekendDailyLimitEnabled = true,
      weekendDailyLimitMinutes = 150,
      bedtimeEnabled = true,
      bedtimeStartHour = 20,
      bedtimeEndHour = 7,
      themeMode = "LIGHT",
      accentTheme = "EMERALD",
      wallpaperPreset = "TWILIGHT",
      gridDensity = "LARGE",
      appSortOrder = "MOST_USED",
      use24HourClock = true
    )
    val originalRules = listOf(
      com.example.data.AppRestriction(
        packageName = "com.kids.stream",
        appName = "Kids Stream",
        isBlocked = false,
        category = "Streaming",
        isPinned = true,
        dailyLimitMinutes = 45
      ),
      com.example.data.AppRestriction(
        packageName = "com.loud.game",
        appName = "Loud Game",
        isBlocked = true,
        category = "Games",
        isPinned = false,
        dailyLimitMinutes = 30
      )
    )

    val json = com.example.data.BackupJsonCodec.encode(originalSettings, originalRules)
    val decoded = com.example.data.BackupJsonCodec.decode(
      json = json,
      currentSettings = ParentalSettings(),
      currentRestrictions = emptyList()
    )

    assertEquals("Kids Room", decoded.settings.profileName)
    assertEquals("4321", decoded.settings.pin)
    assertEquals(90, decoded.settings.dailyLimitMinutes)
    assertTrue(decoded.settings.weekendDailyLimitEnabled)
    assertEquals(150, decoded.settings.weekendDailyLimitMinutes)
    assertEquals("LIGHT", decoded.settings.themeMode)
    assertEquals("EMERALD", decoded.settings.accentTheme)
    assertEquals("TWILIGHT", decoded.settings.wallpaperPreset)
    assertEquals("LARGE", decoded.settings.gridDensity)
    assertEquals("MOST_USED", decoded.settings.appSortOrder)
    assertTrue(decoded.settings.use24HourClock)
    assertTrue(decoded.settings.hasCompletedOnboarding)
    assertEquals(2, decoded.restrictions.size)
    assertEquals(45, decoded.restrictions.first { it.packageName == "com.kids.stream" }.dailyLimitMinutes)
    assertTrue(decoded.restrictions.first { it.packageName == "com.kids.stream" }.isPinned)
    assertTrue(decoded.restrictions.first { it.packageName == "com.loud.game" }.isBlocked)

    // Invalid app marker must throw
    var rejectedWrongApp = false
    try {
      com.example.data.BackupJsonCodec.decode(
        json = """{"app":"OtherApp","schemaVersion":1,"settings":{}}""",
        currentSettings = ParentalSettings(),
        currentRestrictions = emptyList()
      )
    } catch (_: IllegalArgumentException) {
      rejectedWrongApp = true
    }
    assertTrue("Backup with foreign app marker must be rejected", rejectedWrongApp)

    // Malformed JSON must throw
    var rejectedMalformed = false
    try {
      com.example.data.BackupJsonCodec.decode(
        json = "{not-valid-json",
        currentSettings = ParentalSettings(),
        currentRestrictions = emptyList()
      )
    } catch (_: Exception) {
      rejectedMalformed = true
    }
    assertTrue("Malformed JSON backup must be rejected", rejectedMalformed)
  }

  @Test
  fun `verify LauncherAppItem daily limit calculations`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val icon = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)!!
    val unlimited = com.example.ui.LauncherAppItem(
      packageName = "com.a",
      appName = "A",
      icon = icon,
      activityName = "Main",
      isBlocked = false,
      dailyLimitMinutes = 0,
      usageTodayMs = 600_000L
    )
    assertFalse(unlimited.isDailyLimitReached)
    assertEquals(-1, unlimited.remainingAppMinutes)

    val partial = unlimited.copy(dailyLimitMinutes = 30, usageTodayMs = 10 * 60_000L)
    assertFalse(partial.isDailyLimitReached)
    assertEquals(20, partial.remainingAppMinutes)

    val exhausted = unlimited.copy(dailyLimitMinutes = 30, usageTodayMs = 30 * 60_000L)
    assertTrue(exhausted.isDailyLimitReached)
    assertEquals(0, exhausted.remainingAppMinutes)
  }

  @Test
  fun `verify sprint 5 defaults, timed pause helpers, and homework backup round trip`() {
    val defaults = ParentalSettings()
    assertEquals(0L, defaults.pauseUntilTimestampMs)
    assertFalse(defaults.isHomeworkMode)

    val now = 1_000_000L

    // Not paused
    assertFalse(com.example.ui.isPauseActive(defaults, now))
    assertEquals(-1L, com.example.ui.getPauseRemainingMs(defaults, now))

    // Indefinite manual pause (pauseUntilTimestampMs == 0L)
    val manualPause = defaults.copy(isTvPaused = true, pauseUntilTimestampMs = 0L)
    assertTrue(com.example.ui.isPauseActive(manualPause, now))
    assertEquals(-1L, com.example.ui.getPauseRemainingMs(manualPause, now))

    // Active timed break (15 min remaining)
    val timedBreak = defaults.copy(isTvPaused = true, pauseUntilTimestampMs = now + 900_000L)
    assertTrue(com.example.ui.isPauseActive(timedBreak, now))
    assertEquals(900_000L, com.example.ui.getPauseRemainingMs(timedBreak, now))

    // Expired timed break
    val expiredBreak = defaults.copy(isTvPaused = true, pauseUntilTimestampMs = now)
    assertFalse(com.example.ui.isPauseActive(expiredBreak, now))
    assertEquals(0L, com.example.ui.getPauseRemainingMs(expiredBreak, now))

    val expiredEarlier = defaults.copy(isTvPaused = true, pauseUntilTimestampMs = now - 5_000L)
    assertFalse(com.example.ui.isPauseActive(expiredEarlier, now))
    assertEquals(0L, com.example.ui.getPauseRemainingMs(expiredEarlier, now))

    // Backup round-trip preserves isHomeworkMode = true
    val hwJson = com.example.data.BackupJsonCodec.encode(
      settings = defaults.copy(isHomeworkMode = true),
      restrictions = emptyList()
    )
    val hwDecoded = com.example.data.BackupJsonCodec.decode(
      json = hwJson,
      currentSettings = ParentalSettings(),
      currentRestrictions = emptyList()
    )
    assertTrue(hwDecoded.settings.isHomeworkMode)

    // Missing isHomeworkMode in legacy backup preserves currentSettings value
    val legacyJson = org.json.JSONObject(hwJson).apply {
      getJSONObject("settings").remove("isHomeworkMode")
    }.toString()
    val legacyFromDefault = com.example.data.BackupJsonCodec.decode(
      json = legacyJson,
      currentSettings = ParentalSettings(),
      currentRestrictions = emptyList()
    )
    assertFalse(legacyFromDefault.settings.isHomeworkMode)
    val legacyPreserved = com.example.data.BackupJsonCodec.decode(
      json = legacyJson,
      currentSettings = ParentalSettings(isHomeworkMode = true),
      currentRestrictions = emptyList()
    )
    assertTrue(legacyPreserved.settings.isHomeworkMode)
  }

  @Test
  fun `verify localized greeting_user formats profile name without hardcoded Leo`() {
    val baseContext = ApplicationProvider.getApplicationContext<Context>()
    val testLocales = listOf("en", "de", "es", "fr", "ar", "ja", "hi", "ko", "pt", "zh")
    for (tag in testLocales) {
      val config = android.content.res.Configuration(baseContext.resources.configuration)
      config.setLocale(java.util.Locale.forLanguageTag(tag))
      val localizedContext = baseContext.createConfigurationContext(config)
      val greeting = localizedContext.getString(R.string.greeting_user, "Alex")
      assertTrue("greeting_user for locale '$tag' must include profile name 'Alex', got: $greeting", greeting.contains("Alex"))
      assertFalse("greeting_user for locale '$tag' must not hardcode 'Leo', got: $greeting", greeting.contains("Leo"))
      assertFalse("greeting_user for locale '$tag' must not hardcode Arabic Leo, got: $greeting", greeting.contains("ليو"))
      assertFalse("greeting_user for locale '$tag' must not hardcode Japanese Leo, got: $greeting", greeting.contains("レオ"))
    }
  }

  @Test
  fun `verify sprint 6 morning alarm lock and custom bedtime message backup round trip`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = LauncherDatabase.getInstance(context)
    val repo = LauncherRepository(context, db.launcherDao())
    val vm = LauncherViewModel(repo)

    val settings = ParentalSettings(
      morningAlarmLockEnabled = true,
      morningAlarmHour = 7,
      morningAlarmMinute = 0,
      bedtimeCustomMessage = "Sleep tight!"
    )

    val morningCal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 5)
      set(Calendar.MINUTE, 30)
    }
    assertTrue(vm.isMorningAlarmLockActive(settings, morningCal))

    val dayCal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 10)
      set(Calendar.MINUTE, 0)
    }
    assertFalse(vm.isMorningAlarmLockActive(settings, dayCal))

    val json = com.example.data.BackupJsonCodec.encode(settings, emptyList())
    val decoded = com.example.data.BackupJsonCodec.decode(json, ParentalSettings(), emptyList())
    assertTrue(decoded.settings.morningAlarmLockEnabled)
    assertEquals(7, decoded.settings.morningAlarmHour)
    assertEquals("Sleep tight!", decoded.settings.bedtimeCustomMessage)
  }

  @Test
  fun `verify sprint 7 bedtime wind-down state calculation and progressive dimming`() {
    val window = com.example.ui.BedtimeWindow(
      startHour = 21,
      startMinute = 0,
      endHour = 7,
      endMinute = 0,
      isWeekendSchedule = false
    )
    val settings = ParentalSettings(
      bedtimeEnabled = true,
      bedtimeWindDownEnabled = true,
      bedtimeWindDownMinutes = 20
    )

    // Disabled wind-down -> inactive
    val cal2050 = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 50)
    }
    val disabledState = com.example.ui.computeWindDownState(
      settings = settings.copy(bedtimeWindDownEnabled = false),
      upcomingWindow = window,
      isBedtimeNow = false,
      isLocked = false,
      isBypassed = false,
      calendar = cal2050
    )
    assertFalse(disabledState.isActive)
    assertEquals(0f, disabledState.dimAlpha, 0.0001f)

    // Parent bypass active -> inactive
    val bypassedState = com.example.ui.computeWindDownState(
      settings = settings,
      upcomingWindow = window,
      isBedtimeNow = false,
      isLocked = false,
      isBypassed = true,
      calendar = cal2050
    )
    assertFalse(bypassedState.isActive)
    assertEquals(0f, bypassedState.dimAlpha, 0.0001f)

    // Outside 20-minute lead window (20:30 = 30m before 21:00) -> inactive
    val cal2030 = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 30)
    }
    val outsideState = com.example.ui.computeWindDownState(
      settings = settings,
      upcomingWindow = window,
      isBedtimeNow = false,
      isLocked = false,
      isBypassed = false,
      calendar = cal2030
    )
    assertFalse(outsideState.isActive)

    // Inside lead window: 15 mins before bedtime vs 2 mins before bedtime -> progressive dimming
    val cal2045 = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 45)
    }
    val cal2058 = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 58)
    }
    val earlyWindDown = com.example.ui.computeWindDownState(
      settings = settings,
      upcomingWindow = window,
      isBedtimeNow = false,
      isLocked = false,
      isBypassed = false,
      calendar = cal2045
    )
    val lateWindDown = com.example.ui.computeWindDownState(
      settings = settings,
      upcomingWindow = window,
      isBedtimeNow = false,
      isLocked = false,
      isBypassed = false,
      calendar = cal2058
    )
    assertTrue(earlyWindDown.isActive)
    assertEquals(15, earlyWindDown.minutesRemaining)
    assertTrue(lateWindDown.isActive)
    assertEquals(2, lateWindDown.minutesRemaining)
    assertTrue(
      "Dimming alpha must increase as bedtime nears (${earlyWindDown.dimAlpha} < ${lateWindDown.dimAlpha})",
      lateWindDown.dimAlpha > earlyWindDown.dimAlpha
    )
    assertTrue(earlyWindDown.dimAlpha in 0.08f..0.42f)
    assertTrue(lateWindDown.dimAlpha in 0.08f..0.42f)
  }

  @Test
  fun `verify sprint 7 recently used apps deduplication, kid mode, and homework filtering`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val icon = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)!!
    val apps = listOf(
      com.example.ui.LauncherAppItem("com.edu.math", "Math Kids", icon, "Main", isBlocked = false, category = "Educational"),
      com.example.ui.LauncherAppItem("com.stream.tv", "Stream TV", icon, "Main", isBlocked = false, category = "Streaming"),
      com.example.ui.LauncherAppItem("com.game.blocked", "Blocked Game", icon, "Main", isBlocked = true, category = "Games")
    )
    val logs = listOf(
      com.example.data.LaunchLog(id = 1, packageName = "com.game.blocked", appName = "Blocked Game", timestamp = 4000L),
      com.example.data.LaunchLog(id = 2, packageName = "com.stream.tv", appName = "Stream TV", timestamp = 3000L),
      com.example.data.LaunchLog(id = 3, packageName = "com.edu.math", appName = "Math Kids", timestamp = 2000L),
      com.example.data.LaunchLog(id = 4, packageName = "com.stream.tv", appName = "Stream TV", timestamp = 1000L)
    )

    // Kid mode normal: excludes blocked, deduplicates com.stream.tv preserving order
    val kidRecent = com.example.ui.computeRecentlyUsedApps(apps, logs, isBypassed = false, isHomeworkMode = false)
    assertEquals(listOf("com.stream.tv", "com.edu.math"), kidRecent.map { it.packageName })

    // Kid mode + Homework mode: educational apps only
    val homeworkRecent = com.example.ui.computeRecentlyUsedApps(apps, logs, isBypassed = false, isHomeworkMode = true)
    assertEquals(listOf("com.edu.math"), homeworkRecent.map { it.packageName })

    // Parent mode (bypassed): includes blocked apps too
    val parentRecent = com.example.ui.computeRecentlyUsedApps(apps, logs, isBypassed = true, isHomeworkMode = true)
    assertEquals(listOf("com.game.blocked", "com.stream.tv", "com.edu.math"), parentRecent.map { it.packageName })
  }

  @Test
  fun `verify sprint 7 weekly usage report csv and plain text summary export`() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 29, 14, 0, 0)
    }
    val todayKey = "2026-12-29"
    val weekly = listOf(
      com.example.data.DailyUsageRecord(dateKey = "2026-12-28", usageMs = 45 * 60_000L),
      com.example.data.DailyUsageRecord(dateKey = "2026-12-27", usageMs = 30 * 60_000L)
    )
    val restrictions = listOf(
      com.example.data.AppRestriction(
        packageName = "com.kids.stream",
        appName = "Kids, Stream",
        category = "Streaming",
        dailyLimitMinutes = 30,
        usageTodayMs = 20 * 60_000L,
        lastUsageDate = todayKey
      ),
      com.example.data.AppRestriction(
        packageName = "com.old.day",
        appName = "Yesterday App",
        category = "Games",
        usageTodayMs = 15 * 60_000L,
        lastUsageDate = "2026-12-28"
      )
    )
    val logs = listOf(
      com.example.data.LaunchLog(packageName = "com.kids.stream", appName = "Kids, Stream", timestamp = 1000L),
      com.example.data.LaunchLog(packageName = "com.kids.stream", appName = "Kids, Stream", timestamp = 2000L)
    )

    val csv = com.example.data.UsageReportExporter.formatCsv(
      profileName = "Alex, Jr.",
      dailyLimitMinutes = 60,
      todayDateKey = todayKey,
      usageTodayMs = 25 * 60_000L,
      weeklyUsage = weekly,
      restrictions = restrictions,
      recentLogs = logs,
      calendar = cal
    )
    assertTrue(csv.startsWith("Section,DateOrApp,CategoryOrInfo,MinutesOrLaunches,DailyLimitMinutes"))
    assertTrue("CSV must quote profile name containing comma", csv.contains("DailyScreenTime,2026-12-29,\"Alex, Jr.\",25,60"))
    assertTrue(csv.contains("DailyScreenTime,2026-12-28,\"Alex, Jr.\",45,60"))
    assertTrue("CSV must include today's per-app usage with escaping", csv.contains("TodayAppUsage,\"Kids, Stream\",Streaming,20,30"))
    assertFalse("CSV must omit stale per-app usage from previous days", csv.contains("Yesterday App"))
    assertTrue(csv.contains("RecentLaunches,\"Kids, Stream\",LaunchCount,2,"))

    val summary = com.example.data.UsageReportExporter.formatPlainTextSummary(
      profileName = "Alex",
      dailyLimitMinutes = 60,
      todayDateKey = todayKey,
      usageTodayMs = 25 * 60_000L,
      weeklyUsage = weekly,
      restrictions = restrictions,
      recentLogs = logs,
      calendar = cal
    )
    assertTrue(summary.contains("Minimal TV Launcher - Weekly Screen Time Report"))
    assertTrue(summary.contains("Profile: Alex"))
    assertTrue(summary.contains("Today: 25m | 7-Day Total: 100m"))
    assertTrue(summary.contains("Kids, Stream: 20m / 30m limit"))
    assertTrue(summary.contains("Kids, Stream: 2 launch(es)"))
  }

  @Test
  fun `verify sprint 7 backup schema v3 round trip with chore rewards and legacy compatibility`() {
    val settings = ParentalSettings(
      bedtimeWindDownEnabled = false,
      bedtimeWindDownMinutes = 25,
      homeLayoutMode = "GRID",
      showRecentlyUsedRow = false
    )
    val chores = listOf(
      com.example.data.ChoreReward(id = 1, title = "Practice piano 20m", bonusMinutes = 20),
      com.example.data.ChoreReward(id = 2, title = "Feed the dog", bonusMinutes = 10)
    )
    val json = com.example.data.BackupJsonCodec.encode(settings, emptyList(), chores)
    val decoded = com.example.data.BackupJsonCodec.decode(json, ParentalSettings(), emptyList())

    assertFalse(decoded.settings.bedtimeWindDownEnabled)
    assertEquals(25, decoded.settings.bedtimeWindDownMinutes)
    assertEquals("GRID", decoded.settings.homeLayoutMode)
    assertFalse(decoded.settings.showRecentlyUsedRow)
    assertNotNull(decoded.choreRewards)
    assertEquals(2, decoded.choreRewards!!.size)
    assertEquals("Practice piano 20m", decoded.choreRewards!![0].title)
    assertEquals(20, decoded.choreRewards!![0].bonusMinutes)

    // Legacy v2 backup without choreRewards leaves choreRewards == null
    val legacyJson = org.json.JSONObject(json).apply {
      put("schemaVersion", 2)
      remove("choreRewards")
    }.toString()
    val legacyDecoded = com.example.data.BackupJsonCodec.decode(legacyJson, ParentalSettings(), emptyList())
    assertEquals(null, legacyDecoded.choreRewards)
  }

  @Test
  fun `verify sprint 7 chore rewards crud and awarding bonus screentime without sample seeding`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = LauncherRepository(context, db.launcherDao())
      val today = repo.getCurrentDateString()
      repo.updateSettings(
        repo.getSettings().copy(
          dailyLimitMinutes = 60,
          usageTodayMs = 45 * 60_000L,
          lastActiveDate = today
        )
      )

      // Fresh install starts clean with no hardcoded sample chores
      assertEquals(0, db.launcherDao().getAllChoreRewards().size)

      repo.addChoreReward("Walk the dog", 20)
      val afterAdd = db.launcherDao().getAllChoreRewards()
      assertEquals(1, afterAdd.size)
      val added = afterAdd.first { it.title == "Walk the dog" }

      repo.awardChoreReward(added.id, added.bonusMinutes, effectiveLimitMinutes = 60)
      val updatedChore = db.launcherDao().getAllChoreRewards().first { it.id == added.id }
      assertEquals(today, updatedChore.lastAwardedDate)
      val updatedSettings = repo.getSettings()
      assertEquals(25 * 60_000L, updatedSettings.usageTodayMs)

      repo.deleteChoreReward(added.id)
      assertEquals(0, db.launcherDao().getAllChoreRewards().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `verify sprint 8 no INTERNET permission declared for offline privacy`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pkgInfo = context.packageManager.getPackageInfo(
      context.packageName,
      PackageManager.GET_PERMISSIONS
    )
    val requested = pkgInfo.requestedPermissions?.toList() ?: emptyList()
    assertFalse(
      "Offline-first launcher should not request android.permission.INTERNET",
      requested.contains(android.Manifest.permission.INTERNET)
    )
  }

  @Test
  fun `verify sprint 8 multi-child profiles creation, switching, isolation, and delete guard`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = LauncherRepository(context, db.launcherDao())
      val today = repo.getCurrentDateString()
      repo.updateSettings(
        repo.getSettings().copy(
          profileName = "Alex",
          dailyLimitMinutes = 60,
          bedtimeStartHour = 21,
          usageTodayMs = 20 * 60_000L,
          lastActiveDate = today
        )
      )
      repo.ensureDefaultKidProfile()
      val initialProfiles = db.launcherDao().getAllKidProfiles()
      assertEquals(1, initialProfiles.size)
      val alexId = initialProfiles.first().id

      // Cannot delete the last remaining profile
      assertFalse(repo.deleteKidProfile(alexId))

      // Add second child profile Maya with tighter limit and earlier bedtime
      val mayaId = repo.addKidProfile(
        name = "Maya",
        avatarColorKey = "ROSE",
        dailyLimitMinutes = 30,
        bedtimeStartHour = 20,
        bedtimeEndHour = 7
      )
      assertTrue(mayaId > 0)

      // Switch to Maya -> ParentalSettings adopts Maya's 30m limit, 8 PM bedtime, and 0 usage
      assertTrue(repo.switchKidProfile(mayaId))
      val mayaSettings = repo.getSettings()
      assertEquals("Maya", mayaSettings.profileName)
      assertEquals(30, mayaSettings.dailyLimitMinutes)
      assertEquals(20, mayaSettings.bedtimeStartHour)
      assertEquals(0L, mayaSettings.usageTodayMs)
      assertEquals(mayaId, mayaSettings.activeProfileId)

      // Record 10 minutes usage for Maya, then switch back to Alex -> Alex still has 20m usage & 60m limit!
      repo.updateSettings(mayaSettings.copy(usageTodayMs = 10 * 60_000L))
      assertTrue(repo.switchKidProfile(alexId))
      val alexSettings = repo.getSettings()
      assertEquals("Alex", alexSettings.profileName)
      assertEquals(60, alexSettings.dailyLimitMinutes)
      assertEquals(21, alexSettings.bedtimeStartHour)
      assertEquals(20 * 60_000L, alexSettings.usageTodayMs)

      // Delete Maya succeeds now that 2 profiles exist
      assertTrue(repo.deleteKidProfile(mayaId))
      assertEquals(1, db.launcherDao().getAllKidProfiles().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `verify sprint 8 daily routine chore progress and balanced viewing streak calculation`() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 29, 15, 0, 0)
    }
    val today = "2026-12-29"
    val chores = listOf(
      com.example.data.ChoreReward(id = 1, title = "Read", bonusMinutes = 15, lastAwardedDate = today),
      com.example.data.ChoreReward(id = 2, title = "Tidy", bonusMinutes = 10, lastAwardedDate = ""),
      com.example.data.ChoreReward(id = 3, title = "Homework", bonusMinutes = 15, lastAwardedDate = today)
    )
    val weekly = listOf(
      com.example.data.DailyUsageRecord(dateKey = "2026-12-28", usageMs = 45 * 60_000L), // under 60m
      com.example.data.DailyUsageRecord(dateKey = "2026-12-27", usageMs = 55 * 60_000L), // under 60m
      com.example.data.DailyUsageRecord(dateKey = "2026-12-26", usageMs = 90 * 60_000L)  // over 60m -> breaks streak
    )

    // Today under limit (30m <= 60m) + yesterday + day before = 3-day streak
    val activeSummary = com.example.ui.computeDailyRoutineSummary(
      chores = chores,
      todayDateKey = today,
      weeklyUsage = weekly,
      dailyLimitMinutes = 60,
      todayUsageMs = 30 * 60_000L,
      calendar = cal
    )
    assertEquals(2, activeSummary.choresCompletedToday)
    assertEquals(3, activeSummary.totalChores)
    assertEquals(3, activeSummary.balancedViewingStreakDays)

    // Exceeded limit today (75m > 60m) -> streak resets to 0
    val exceededSummary = com.example.ui.computeDailyRoutineSummary(
      chores = chores,
      todayDateKey = today,
      weeklyUsage = weekly,
      dailyLimitMinutes = 60,
      todayUsageMs = 75 * 60_000L,
      calendar = cal
    )
    assertEquals(0, exceededSummary.balancedViewingStreakDays)
  }

  @Test
  fun `verify sprint 8 backup schema v4 round trip with ambient settings and kid profiles`() {
    val settings = ParentalSettings(
      ambientClockEnabled = false,
      ambientIdleMinutes = 10,
      ambientFamilyMessage = "Dinner at 6:30 PM!"
    )
    val profiles = listOf(
      com.example.data.KidProfile(id = 1, name = "Alex", avatarColorKey = "INDIGO", dailyLimitMinutes = 60, bedtimeStartHour = 21, isActive = true),
      com.example.data.KidProfile(id = 2, name = "Maya", avatarColorKey = "EMERALD", dailyLimitMinutes = 45, bedtimeStartHour = 20, isActive = false)
    )

    val json = com.example.data.BackupJsonCodec.encode(settings, emptyList(), emptyList(), profiles)
    val decoded = com.example.data.BackupJsonCodec.decode(json, ParentalSettings(), emptyList())

    assertFalse(decoded.settings.ambientClockEnabled)
    assertEquals(10, decoded.settings.ambientIdleMinutes)
    assertEquals("Dinner at 6:30 PM!", decoded.settings.ambientFamilyMessage)
    assertNotNull(decoded.kidProfiles)
    assertEquals(2, decoded.kidProfiles!!.size)
    assertEquals("Maya", decoded.kidProfiles!![1].name)
    assertEquals("EMERALD", decoded.kidProfiles!![1].avatarColorKey)
    assertEquals(45, decoded.kidProfiles!![1].dailyLimitMinutes)
    assertEquals(20, decoded.kidProfiles!![1].bedtimeStartHour)

    // Legacy v3 backup without kidProfiles leaves kidProfiles == null
    val legacyV3 = org.json.JSONObject(json).apply {
      put("schemaVersion", 3)
      remove("kidProfiles")
    }.toString()
    val decodedV3 = com.example.data.BackupJsonCodec.decode(legacyV3, ParentalSettings(), emptyList())
    assertEquals(null, decodedV3.kidProfiles)
  }

  @Test
  fun `verify migration 5 to 12 succeeds when securityQuestion column already exists`(): Unit = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_dup_col_test.db"
    context.deleteDatabase(dbName)

    val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
    rawDb.execSQL(
      """
      CREATE TABLE IF NOT EXISTS parental_settings (
        id INTEGER NOT NULL PRIMARY KEY,
        profileName TEXT NOT NULL,
        pin TEXT NOT NULL,
        recoveryEmail TEXT NOT NULL,
        dailyLimitMinutes INTEGER NOT NULL,
        bedtimeStartHour INTEGER NOT NULL,
        bedtimeStartMinute INTEGER NOT NULL,
        bedtimeEndHour INTEGER NOT NULL,
        bedtimeEndMinute INTEGER NOT NULL,
        usageTodayMs INTEGER NOT NULL,
        lastActiveTimestamp INTEGER NOT NULL,
        lastActiveDate TEXT NOT NULL,
        themeMode TEXT NOT NULL,
        appLaunchCount INTEGER NOT NULL,
        hasRatedApp INTEGER NOT NULL,
        hasSharedApp INTEGER NOT NULL,
        hasDismissedRatingPrompt INTEGER NOT NULL,
        hasDismissedSharePrompt INTEGER NOT NULL,
        nextPromptLaunchThreshold INTEGER NOT NULL,
        hasCompletedOnboarding INTEGER NOT NULL,
        lastPromptTimestampMs INTEGER NOT NULL,
        securityQuestion TEXT NOT NULL DEFAULT ''
      )
      """.trimIndent()
    )
    rawDb.execSQL(
      """
      CREATE TABLE IF NOT EXISTS app_restrictions (
        packageName TEXT NOT NULL PRIMARY KEY,
        appName TEXT NOT NULL,
        isBlocked INTEGER NOT NULL,
        launchCount INTEGER NOT NULL,
        category TEXT NOT NULL
      )
      """.trimIndent()
    )
    rawDb.execSQL(
      """
      CREATE TABLE IF NOT EXISTS launch_logs (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        packageName TEXT NOT NULL,
        appName TEXT NOT NULL,
        timestamp INTEGER NOT NULL
      )
      """.trimIndent()
    )
    rawDb.execSQL(
      """
      INSERT INTO parental_settings (
        id, profileName, pin, recoveryEmail, dailyLimitMinutes,
        bedtimeStartHour, bedtimeStartMinute, bedtimeEndHour, bedtimeEndMinute,
        usageTodayMs, lastActiveTimestamp, lastActiveDate, themeMode,
        appLaunchCount, hasRatedApp, hasSharedApp, hasDismissedRatingPrompt,
        hasDismissedSharePrompt, nextPromptLaunchThreshold,
        hasCompletedOnboarding, lastPromptTimestampMs, securityQuestion
      ) VALUES (
        0, 'Alex', '1234', '', 60,
        21, 0, 6, 0,
        0, 0, '2026-12-29', 'DARK',
        5, 0, 0, 0,
        0, 30,
        1, 0, 'Favorite pet?'
      )
      """.trimIndent()
    )
    rawDb.version = 5
    rawDb.close()

    val migratedDb = androidx.room.Room.databaseBuilder(
      context,
      LauncherDatabase::class.java,
      dbName
    )
      .addMigrations(
        LauncherDatabase.MIGRATION_4_5,
        LauncherDatabase.MIGRATION_5_6,
        LauncherDatabase.MIGRATION_6_7,
        LauncherDatabase.MIGRATION_7_8,
        LauncherDatabase.MIGRATION_8_9,
        LauncherDatabase.MIGRATION_9_10,
        LauncherDatabase.MIGRATION_10_11,
        LauncherDatabase.MIGRATION_11_12,
        LauncherDatabase.MIGRATION_12_13
      )
      .allowMainThreadQueries()
      .build()

    val loaded = migratedDb.launcherDao().getSettings()
    assertNotNull(loaded)
    assertEquals("Alex", loaded!!.profileName)
    assertEquals("Favorite pet?", loaded.securityQuestion)
    assertEquals("1234", loaded.pin)
    assertEquals(true, loaded.ambientClockEnabled)
    assertEquals(true, loaded.ambientBurnInDriftEnabled)
    assertEquals(true, loaded.ambientNightDimEnabled)

    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `verify sprint 9 migration 12 to 13 adds v2_5 columns and preserves existing data`(): Unit = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_12_13_test.db"
    context.deleteDatabase(dbName)

    val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
    rawDb.execSQL(
      """
      CREATE TABLE IF NOT EXISTS parental_settings (
        id INTEGER NOT NULL PRIMARY KEY,
        profileName TEXT NOT NULL, pin TEXT NOT NULL, recoveryEmail TEXT NOT NULL,
        dailyLimitMinutes INTEGER NOT NULL, bedtimeStartHour INTEGER NOT NULL,
        bedtimeStartMinute INTEGER NOT NULL, bedtimeEndHour INTEGER NOT NULL,
        bedtimeEndMinute INTEGER NOT NULL, usageTodayMs INTEGER NOT NULL,
        lastActiveTimestamp INTEGER NOT NULL, lastActiveDate TEXT NOT NULL,
        themeMode TEXT NOT NULL, appLaunchCount INTEGER NOT NULL,
        hasRatedApp INTEGER NOT NULL, hasSharedApp INTEGER NOT NULL,
        hasDismissedRatingPrompt INTEGER NOT NULL, hasDismissedSharePrompt INTEGER NOT NULL,
        nextPromptLaunchThreshold INTEGER NOT NULL, hasCompletedOnboarding INTEGER NOT NULL,
        lastPromptTimestampMs INTEGER NOT NULL, securityQuestion TEXT NOT NULL,
        securityAnswerHash TEXT NOT NULL, parentAutoLockMinutes INTEGER NOT NULL,
        bedtimeEnabled INTEGER NOT NULL, weekendBedtimeEnabled INTEGER NOT NULL,
        weekendBedtimeStartHour INTEGER NOT NULL, weekendBedtimeEndHour INTEGER NOT NULL,
        weekendDailyLimitEnabled INTEGER NOT NULL, weekendDailyLimitMinutes INTEGER NOT NULL,
        gridDensity TEXT NOT NULL, appSortOrder TEXT NOT NULL, use24HourClock INTEGER NOT NULL,
        isTvPaused INTEGER NOT NULL, accentTheme TEXT NOT NULL, wallpaperPreset TEXT NOT NULL,
        pauseUntilTimestampMs INTEGER NOT NULL, isHomeworkMode INTEGER NOT NULL,
        bedtimeCustomMessage TEXT NOT NULL, morningAlarmLockEnabled INTEGER NOT NULL,
        morningAlarmHour INTEGER NOT NULL, morningAlarmMinute INTEGER NOT NULL,
        morningAlarmCustomMessage TEXT NOT NULL, bedtimeWindDownEnabled INTEGER NOT NULL,
        bedtimeWindDownMinutes INTEGER NOT NULL, homeLayoutMode TEXT NOT NULL,
        showRecentlyUsedRow INTEGER NOT NULL, activeProfileId INTEGER NOT NULL,
        ambientClockEnabled INTEGER NOT NULL, ambientIdleMinutes INTEGER NOT NULL,
        ambientFamilyMessage TEXT NOT NULL
      )
      """.trimIndent()
    )
    rawDb.execSQL(
      """
      CREATE TABLE IF NOT EXISTS kid_profiles (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
        avatarColorKey TEXT NOT NULL, dailyLimitMinutes INTEGER NOT NULL,
        weekendDailyLimitEnabled INTEGER NOT NULL, weekendDailyLimitMinutes INTEGER NOT NULL,
        bedtimeEnabled INTEGER NOT NULL, bedtimeStartHour INTEGER NOT NULL,
        bedtimeEndHour INTEGER NOT NULL, weekendBedtimeEnabled INTEGER NOT NULL,
        weekendBedtimeStartHour INTEGER NOT NULL, weekendBedtimeEndHour INTEGER NOT NULL,
        usageTodayMs INTEGER NOT NULL, lastActiveDate TEXT NOT NULL, isActive INTEGER NOT NULL
      )
      """.trimIndent()
    )
    rawDb.execSQL(
      "CREATE TABLE IF NOT EXISTS chore_rewards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, bonusMinutes INTEGER NOT NULL, lastAwardedDate TEXT NOT NULL)"
    )
    rawDb.execSQL(
      "CREATE TABLE IF NOT EXISTS app_restrictions (packageName TEXT NOT NULL PRIMARY KEY, appName TEXT NOT NULL, isBlocked INTEGER NOT NULL, launchCount INTEGER NOT NULL, category TEXT NOT NULL, isPinned INTEGER NOT NULL, dailyLimitMinutes INTEGER NOT NULL, usageTodayMs INTEGER NOT NULL, lastUsageDate TEXT NOT NULL)"
    )
    rawDb.execSQL(
      "CREATE TABLE IF NOT EXISTS launch_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, packageName TEXT NOT NULL, appName TEXT NOT NULL, timestamp INTEGER NOT NULL)"
    )
    rawDb.execSQL(
      "CREATE TABLE IF NOT EXISTS daily_usage_history (dateKey TEXT NOT NULL PRIMARY KEY, usageMs INTEGER NOT NULL)"
    )
    rawDb.execSQL("INSERT INTO kid_profiles (id, name, avatarColorKey, dailyLimitMinutes, weekendDailyLimitEnabled, weekendDailyLimitMinutes, bedtimeEnabled, bedtimeStartHour, bedtimeEndHour, weekendBedtimeEnabled, weekendBedtimeStartHour, weekendBedtimeEndHour, usageTodayMs, lastActiveDate, isActive) VALUES (1, 'Maya', 'EMERALD', 45, 0, 120, 1, 20, 7, 0, 22, 8, 0, '2026-12-29', 1)")
    rawDb.execSQL("INSERT INTO chore_rewards (id, title, bonusMinutes, lastAwardedDate) VALUES (1, 'Brush teeth', 10, '')")
    rawDb.execSQL("INSERT INTO parental_settings VALUES (0, 'Maya', '4321', '', 45, 20, 0, 7, 0, 0, 0, '2026-12-29', 'DARK', 3, 0, 0, 0, 0, 30, 1, 0, '', '', 15, 1, 0, 22, 8, 0, 120, 'COMFORTABLE', 'AZ', 0, 0, 'INDIGO', 'MINIMAL', 0, 0, '', 0, 7, 0, '', 1, 15, 'ROWS', 1, 1, 1, 5, 'Family time')")
    rawDb.version = 12
    rawDb.close()

    val db = androidx.room.Room.databaseBuilder(context, LauncherDatabase::class.java, dbName)
      .addMigrations(LauncherDatabase.MIGRATION_12_13)
      .allowMainThreadQueries()
      .build()

    val profile = db.launcherDao().getKidProfileById(1)
    assertNotNull(profile)
    assertEquals("Maya", profile!!.name)
    assertEquals("", profile.blockedPackagesCsv)
    val chores = db.launcherDao().getAllChoreRewards()
    assertEquals(1, chores.size)
    assertEquals(0, chores[0].profileId)
    val settings = db.launcherDao().getSettings()
    assertEquals("Family time", settings!!.ambientFamilyMessage)
    assertEquals(true, settings.ambientBurnInDriftEnabled)
    assertEquals(true, settings.ambientNightDimEnabled)

    db.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `verify sprint 9 per-child blocked apps, profile editor, and chore reassignment on delete`(): Unit = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.launcherDao()
      val repo = LauncherRepository(context, dao)
      dao.insertAppRestrictions(
        listOf(
          com.example.data.AppRestriction("com.video.kids", "Kids Video", isBlocked = false, category = "Streaming"),
          com.example.data.AppRestriction("com.edu.math", "Math Fun", isBlocked = false, category = "Educational")
        )
      )
      repo.ensureDefaultKidProfile()
      val firstId = repo.getSettings().activeProfileId
      val secondId = repo.addKidProfile("Maya", "EMERALD", dailyLimitMinutes = 45, bedtimeStartHour = 20)

      // Update first profile to block com.video.kids
      repo.updateKidProfile(
        profileId = firstId,
        name = "Alex Jr",
        avatarColorKey = "OCEAN",
        dailyLimitMinutes = 50,
        bedtimeEnabled = true,
        bedtimeStartHour = 21,
        bedtimeEndHour = 7,
        blockedPackages = setOf("com.video.kids")
      )
      assertEquals("Alex Jr", repo.getSettings().profileName)
      assertTrue(dao.getAllAppRestrictions().first { it.packageName == "com.video.kids" }.isBlocked)

      // Assign chore to Maya
      repo.addChoreReward("Practice violin", 20, profileId = secondId)
      val chore = dao.getAllChoreRewards().first { it.title == "Practice violin" }
      assertEquals(secondId, chore.profileId)

      // Switch to Maya -> com.video.kids should unblock for her
      repo.switchKidProfile(secondId)
      assertFalse(dao.getAllAppRestrictions().first { it.packageName == "com.video.kids" }.isBlocked)
      assertEquals(1, com.example.ui.filterChoresForProfile(dao.getAllChoreRewards(), secondId).size)
      assertEquals(0, com.example.ui.filterChoresForProfile(dao.getAllChoreRewards(), firstId).size)

      // Switch back to Alex Jr -> com.video.kids is blocked again
      repo.switchKidProfile(firstId)
      assertTrue(dao.getAllAppRestrictions().first { it.packageName == "com.video.kids" }.isBlocked)

      // Deleting Maya resets her chore assignment back to shared (profileId = 0)
      repo.deleteKidProfile(secondId)
      val afterDelete = dao.getAllChoreRewards().first { it.title == "Practice violin" }
      assertEquals(0, afterDelete.profileId)
    } finally {
      db.close()
    }
  }

  @Test
  fun `verify sprint 9 ambient scheduled notes, night dim mode, and oled drift helpers`() {
    val settings = ParentalSettings(
      ambientFamilyMessage = "Fallback note",
      ambientMorningMessage = "Good morning, breakfast at 7:30!",
      ambientAfternoonMessage = "Homework before TV.",
      ambientEveningMessage = "Wind down for bedtime.",
      ambientNightDimEnabled = true
    )

    val morningCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 8) }
    val afternoonCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 15) }
    val eveningCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 21) }

    val morningNote = com.example.ui.resolveScheduledAmbientMessage(settings, morningCal)
    assertEquals(com.example.ui.AmbientNoteSlot.MORNING, morningNote.slot)
    assertEquals("Good morning, breakfast at 7:30!", morningNote.message)

    val afternoonNote = com.example.ui.resolveScheduledAmbientMessage(settings, afternoonCal)
    assertEquals(com.example.ui.AmbientNoteSlot.AFTERNOON, afternoonNote.slot)

    val eveningNote = com.example.ui.resolveScheduledAmbientMessage(settings, eveningCal)
    assertEquals(com.example.ui.AmbientNoteSlot.EVENING, eveningNote.slot)

    assertFalse(com.example.ui.isAmbientNightDimActive(settings, isBedtimeNow = false, calendar = afternoonCal))
    assertTrue(com.example.ui.isAmbientNightDimActive(settings, isBedtimeNow = false, calendar = eveningCal))
    assertTrue(com.example.ui.isAmbientNightDimActive(settings, isBedtimeNow = true, calendar = afternoonCal))
    assertFalse(com.example.ui.isAmbientNightDimActive(settings.copy(ambientNightDimEnabled = false), isBedtimeNow = true, calendar = eveningCal))

    val step0 = com.example.ui.computeBurnInDriftOffset(0)
    val step3 = com.example.ui.computeBurnInDriftOffset(3)
    assertTrue("OLED drift offset must vary across steps", step0 != step3)
    assertEquals(step0, com.example.ui.computeBurnInDriftOffset(12))
  }

  @Test
  fun `verify sprint 9 backup schema v5 round trip and v4 compatibility`() {
    val settings = ParentalSettings(
      ambientBurnInDriftEnabled = false,
      ambientNightDimEnabled = false,
      ambientMorningMessage = "Brush teeth",
      ambientAfternoonMessage = "Read 20m",
      ambientEveningMessage = "Sweet dreams"
    )
    val profiles = listOf(
      com.example.data.KidProfile(id = 1, name = "Alex", blockedPackagesCsv = "com.game.a,com.video.b", isActive = true)
    )
    val chores = listOf(
      com.example.data.ChoreReward(id = 1, title = "Water plants", bonusMinutes = 10, profileId = 1)
    )

    val json = com.example.data.BackupJsonCodec.encode(settings, emptyList(), chores, profiles)
    val decoded = com.example.data.BackupJsonCodec.decode(json, ParentalSettings(), emptyList())

    assertFalse(decoded.settings.ambientBurnInDriftEnabled)
    assertFalse(decoded.settings.ambientNightDimEnabled)
    assertEquals("Brush teeth", decoded.settings.ambientMorningMessage)
    assertEquals("Read 20m", decoded.settings.ambientAfternoonMessage)
    assertEquals("Sweet dreams", decoded.settings.ambientEveningMessage)
    assertEquals("com.game.a,com.video.b", decoded.kidProfiles!![0].blockedPackagesCsv)
    assertEquals(1, decoded.choreRewards!![0].profileId)

    // Backward compat with v4 JSON
    val legacyV4 = org.json.JSONObject(json).apply { put("schemaVersion", 4) }.toString()
    val decodedV4 = com.example.data.BackupJsonCodec.decode(legacyV4, ParentalSettings(), emptyList())
    assertEquals("Alex", decodedV4.kidProfiles!![0].name)
  }

  @Test
  fun `verify post-midnight bedtime schedule only locks carryover morning`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = LauncherDatabase.getInstance(context)
    val repo = LauncherRepository(context, db.launcherDao())
    val vm = LauncherViewModel(repo)

    // Weekend bedtime starts at 1:00 AM and ends at 8:00 AM (Fri & Sat nights)
    val settings = ParentalSettings(
      bedtimeEnabled = true,
      bedtimeStartHour = 21,
      bedtimeEndHour = 6,
      weekendBedtimeEnabled = true,
      weekendBedtimeStartHour = 1,
      weekendBedtimeEndHour = 8
    )

    // Friday 7:00 AM (after Thursday weekday night ending 6 AM) -> must NOT lock for Friday night's 1 AM-8 AM slot
    val friday0700 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 0)
    }
    assertFalse(vm.isBedtimeActive(settings, friday0700))

    // Saturday 1:30 AM (Friday night's post-midnight bedtime) -> must lock
    val saturday0130 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.SATURDAY)
      set(Calendar.HOUR_OF_DAY, 1)
      set(Calendar.MINUTE, 30)
    }
    assertTrue(vm.isBedtimeActive(settings, saturday0130))

    // Sunday 1:30 AM (Saturday night's post-midnight bedtime) -> must lock
    val sunday0130 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
      set(Calendar.HOUR_OF_DAY, 1)
      set(Calendar.MINUTE, 30)
    }
    assertTrue(vm.isBedtimeActive(settings, sunday0130))

    // Monday 7:00 AM (after Sunday weekday night ending 6 AM) -> must NOT lock
    val monday0700 = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 0)
    }
    assertFalse(vm.isBedtimeActive(settings, monday0700))
  }

  @Test
  fun `verify importBackupJson remaps chore profileId to newly generated kid profile id`(): Unit = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.launcherDao()
      val repo = LauncherRepository(context, dao)
      val backupProfiles = listOf(
        com.example.data.KidProfile(id = 42, name = "Alex", isActive = true),
        com.example.data.KidProfile(id = 99, name = "Maya", isActive = false)
      )
      val backupChores = listOf(
        com.example.data.ChoreReward(id = 1, title = "Shared chore", bonusMinutes = 10, profileId = 0),
        com.example.data.ChoreReward(id = 2, title = "Maya reading", bonusMinutes = 15, profileId = 99),
        com.example.data.ChoreReward(id = 3, title = "Orphaned chore", bonusMinutes = 10, profileId = 999)
      )
      val json = com.example.data.BackupJsonCodec.encode(
        settings = ParentalSettings(profileName = "Alex"),
        restrictions = emptyList(),
        choreRewards = backupChores,
        kidProfiles = backupProfiles
      )

      val result = repo.importBackupJson(json)
      assertTrue(result.isSuccess)

      val restoredProfiles = dao.getAllKidProfiles()
      val restoredMaya = restoredProfiles.first { it.name == "Maya" }
      assertNotEquals("Restored Maya profile should get a new auto-generated ID", 99, restoredMaya.id)

      val restoredChores = dao.getAllChoreRewards().associateBy { it.title }
      assertEquals(0, restoredChores["Shared chore"]!!.profileId)
      assertEquals(restoredMaya.id, restoredChores["Maya reading"]!!.profileId)
      assertEquals(0, restoredChores["Orphaned chore"]!!.profileId)
    } finally {
      db.close()
    }
  }

  @Test
  fun `verify active kid profile stays synced on bedtime toggle and resetTodayUsage`(): Unit = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.launcherDao()
      val repo = LauncherRepository(context, dao)
      repo.ensureDefaultKidProfile()
      val activeId = repo.getSettings().activeProfileId
      repo.updateSettings(repo.getSettings().copy(usageTodayMs = 30 * 60_000L, bedtimeEnabled = true))

      repo.setBedtimeEnabled(false)
      assertFalse(dao.getKidProfileById(activeId)!!.bedtimeEnabled)

      repo.resetTodayUsage()
      assertEquals(0L, dao.getKidProfileById(activeId)!!.usageTodayMs)
    } finally {
      db.close()
    }
  }
}
