package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.LauncherDatabase
import com.example.data.LauncherRepository
import com.example.ui.FullscreenLockOverlay
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.LockReason
import com.example.ui.ParentalSettingsScreen
import com.example.ui.PauseAndFocusDialog
import com.example.ui.TvPinPadDialog
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class LauncherUiNavigationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `fullscreen bedtime lock overlay displays custom message and triggers override`() {
        var overrideClicked = false
        val customBedtimeMsg = "Sweet dreams, Alex! TV opens at 7 AM."

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                FullscreenLockOverlay(
                    reason = LockReason.BEDTIME,
                    customMessage = customBedtimeMsg,
                    onBypassClicked = { overrideClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lock_overlay_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lock_overlay_message")
            .assertIsDisplayed()
            .assertTextContains(customBedtimeMsg)
        composeTestRule.onNodeWithTag("lock_override_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue("Override button must invoke callback", overrideClicked)
    }

    @Test
    fun `fullscreen morning alarm lock overlay displays unlock time pill and custom morning message`() {
        var overrideClicked = false
        val morningMsg = "Good morning! Eat breakfast before TV."

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                FullscreenLockOverlay(
                    reason = LockReason.MORNING_ALARM,
                    customMessage = morningMsg,
                    morningAlarmUnlockLabel = "7:30 AM",
                    onBypassClicked = { overrideClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lock_overlay_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lock_overlay_message")
            .assertIsDisplayed()
            .assertTextContains(morningMsg)
        composeTestRule.onNodeWithTag("lock_morning_alarm_unlock_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unlocks at 7:30 AM").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lock_override_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(overrideClicked)
    }

    @Test
    fun `fullscreen paused overlay renders timed break countdown pill`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                FullscreenLockOverlay(
                    reason = LockReason.PAUSED,
                    pauseRemainingMs = 125_000L,
                    onBypassClicked = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lock_paused_countdown_pill").assertIsDisplayed()
    }

    @Test
    fun `pause and focus dialog dispatches timed break and homework mode callbacks`() {
        var selectedMinutes = -1
        var homeworkToggledTo: Boolean? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                PauseAndFocusDialog(
                    isHomeworkMode = false,
                    onDismiss = {},
                    onSelectBreakDuration = { selectedMinutes = it },
                    onToggleHomeworkMode = { homeworkToggledTo = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pause_option_30m")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(30, selectedMinutes)

        composeTestRule.onNodeWithTag("homework_mode_dialog_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, homeworkToggledTo)
    }

    @Test
    fun `tv pin pad dialog enters 4-digit pin and invokes callback`() {
        var enteredPin = ""

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                TvPinPadDialog(
                    onDismiss = {},
                    onPinEntered = { enteredPin = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        composeTestRule.onNodeWithText("4").performClick()
        composeTestRule.waitForIdle()

        assertEquals("1234", enteredPin)
    }

    @Test
    fun `parental settings screen navigates across tabs and controls bedtime and morning alarm`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LauncherRepository(context, db.launcherDao())
            runBlocking {
                val current = repo.getSettings()
                repo.updateSettings(current.copy(hasCompletedOnboarding = true))
            }
            val vm = LauncherViewModel(repo)

            var closed = false
            composeTestRule.setContent {
                MyApplicationTheme(darkTheme = true) {
                    ParentalSettingsScreen(
                        viewModel = vm,
                        onCloseSettings = { closed = true }
                    )
                }
            }

            // Pump main looper & Room IO executors until ViewModel emits LauncherUiState.Success
            composeTestRule.waitUntil(timeoutMillis = 10_000L) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value is LauncherUiState.Success
            }
            composeTestRule.waitForIdle()

            // Navigate to Bedtime Schedule tab
            composeTestRule.onNodeWithTag("settings_tab_bedtime_schedule")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("bedtime_master_toggle").assertIsDisplayed()
            composeTestRule.onNodeWithTag("bedtime_custom_message_input")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("morning_alarm_toggle")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()

            // Navigate to Screentime Limits tab
            composeTestRule.onNodeWithTag("settings_tab_screentime_limit")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()

            // Navigate to Display & Theme tab
            composeTestRule.onNodeWithTag("settings_tab_theme_appearance")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()

            // Exit Parental Settings
            composeTestRule.onNodeWithTag("settings_exit_button")
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()

            assertTrue("Clicking exit button must trigger onCloseSettings", closed)
        } finally {
            db.close()
        }
    }

    @Test
    fun `chore bonus dialog displays checklist, awarded badge, and dispatches callbacks`() {
        val today = "2026-12-29"
        val chores = listOf(
            com.example.data.ChoreReward(id = 1, title = "Read 20 minutes", bonusMinutes = 15, lastAwardedDate = today),
            com.example.data.ChoreReward(id = 2, title = "Tidy bedroom", bonusMinutes = 10, lastAwardedDate = "")
        )
        var selectedChoreId = -1
        var quick15Clicked = false

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.ChoreBonusDialog(
                    chores = chores,
                    todayDateKey = today,
                    onDismiss = {},
                    onSelectChore = { selectedChoreId = it.id },
                    onQuickPlus15m = { quick15Clicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chore_bonus_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read 20 minutes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Awarded today").assertIsDisplayed()

        composeTestRule.onNodeWithTag("chore_dialog_award_2")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, selectedChoreId)

        composeTestRule.onNodeWithTag("chore_dialog_quick_15m")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(quick15Clicked)
    }

    @Test
    fun `home layout toggle switches between category rows and classic grid with recently used row`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher)!!
        val sampleApps = listOf(
            com.example.ui.LauncherAppItem("com.stream.one", "Stream One", icon, "Main", isBlocked = false, category = "Streaming", isPinned = true),
            com.example.ui.LauncherAppItem("com.edu.one", "Learn One", icon, "Main", isBlocked = false, category = "Educational")
        )
        val recentApps = listOf(sampleApps[1])

        composeTestRule.setContent {
            val layoutModeState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("ROWS") }
            val searchFocusRequester = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
            MyApplicationTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.HomeFilterAndSearchBar(
                        selectedCategory = "All",
                        searchQuery = "",
                        isSearchActive = false,
                        searchFocusRequester = searchFocusRequester,
                        appSortOrder = "AZ",
                        homeLayoutMode = layoutModeState.value,
                        onToggleSearch = {},
                        onSearchQueryChange = {},
                        onClearOrCloseSearch = {},
                        onSelectCategory = {},
                        onToggleLayoutMode = {
                            layoutModeState.value = if (layoutModeState.value == "ROWS") "GRID" else "ROWS"
                        },
                        onToggleSortOrder = {}
                    )
                    if (layoutModeState.value == "ROWS") {
                        com.example.ui.HomeCategoryRowsView(
                            visibleApps = sampleApps,
                            recentlyUsedApps = recentApps,
                            pinnedApps = listOf(sampleApps[0]),
                            isCompact = false,
                            gridDensity = "COMFORTABLE",
                            isBypassed = false,
                            onLaunchApp = {},
                            onLongPressApp = {}
                        )
                    } else {
                        com.example.ui.HomeClassicGridView(
                            recentlyUsedApps = recentApps,
                            showRecentlyUsedStrip = true,
                            showPinnedSplit = true,
                            pinnedApps = listOf(sampleApps[0]),
                            remainingApps = listOf(sampleApps[1]),
                            isCompact = false,
                            gridDensity = "COMFORTABLE",
                            isBypassed = false,
                            onLaunchApp = {},
                            onLongPressApp = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Default ROWS mode displays category rows list and Recently Used row
        composeTestRule.onNodeWithTag("home_category_rows_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_row_recent").assertIsDisplayed()

        // Toggle to GRID mode
        composeTestRule.onNodeWithTag("home_layout_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_classic_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_row_recent").assertIsDisplayed()
    }

    @Test
    fun `parental settings exposes sprint 7 wind-down, chore bonus, layout, and report export controls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LauncherRepository(context, db.launcherDao())
            runBlocking {
                val current = repo.getSettings()
                repo.updateSettings(current.copy(hasCompletedOnboarding = true))
                repo.addChoreReward("Read a book", 15)
            }
            val vm = LauncherViewModel(repo)

            composeTestRule.setContent {
                MyApplicationTheme(darkTheme = true) {
                    ParentalSettingsScreen(
                        viewModel = vm,
                        onCloseSettings = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 10_000L) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value is LauncherUiState.Success
            }
            composeTestRule.waitForIdle()

            // Bedtime tab -> wind-down toggle & lead-time chips
            composeTestRule.onNodeWithTag("settings_tab_bedtime_schedule")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("bedtime_wind_down_toggle")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("morning_alarm_toggle")
                .performScrollTo()
            composeTestRule.onNodeWithTag("wind_down_mins_20")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()

            // Screentime tab -> chore & reading bonus checklist & add button
            composeTestRule.onNodeWithTag("settings_tab_screentime_limit")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("screentime_lazy_column")
                .performScrollToNode(androidx.compose.ui.test.hasTestTag("chore_title_input"))
            composeTestRule.onNodeWithTag("chore_title_input")
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("screentime_lazy_column")
                .performScrollToNode(androidx.compose.ui.test.hasTestTag("chore_add_button"))
            composeTestRule.onNodeWithTag("chore_add_button")
                .performScrollTo()
                .assertIsDisplayed()

            // Display & Theme tab -> layout selector & recently used toggle
            composeTestRule.onNodeWithTag("settings_tab_theme_appearance")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("layout_mode_GRID")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.onNodeWithTag("recently_used_row_toggle")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()

            // Activity Monitoring tab -> Export CSV & Share Report buttons
            composeTestRule.onNodeWithTag("settings_tab_supervision_logs")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("export_weekly_csv_button")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("share_weekly_report_button")
                .performScrollTo()
                .assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun `kid profile switcher dialog renders child profiles and selects target profile`() {
        val profiles = listOf(
            com.example.data.KidProfile(id = 1, name = "Alex", avatarColorKey = "INDIGO", dailyLimitMinutes = 60, bedtimeStartHour = 21, isActive = true),
            com.example.data.KidProfile(id = 2, name = "Maya", avatarColorKey = "ROSE", dailyLimitMinutes = 30, bedtimeStartHour = 20, isActive = false)
        )
        var pickedProfileId = -1

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.KidProfileSwitcherDialog(
                    profiles = profiles,
                    activeProfileId = 1,
                    use24HourClock = false,
                    onDismiss = {},
                    onSelectProfile = { pickedProfileId = it.id }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("kid_profile_switcher_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alex").assertIsDisplayed()
        composeTestRule.onNodeWithText("Maya").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_switcher_item_2")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, pickedProfileId)
    }

    @Test
    fun `ambient idle clock displays clock, family message, routine pills, and wakes on tap`() {
        var woke = false
        val routine = com.example.ui.DailyRoutineSummary(
            choresCompletedToday = 2,
            totalChores = 4,
            balancedViewingStreakDays = 5
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.HomeAmbientClockScreen(
                    currentTime = "07:45 PM",
                    profileName = "Maya",
                    avatarColorKey = "EMERALD",
                    familyMessage = "Story time at 8 PM!",
                    bedtimeLabel = "Bedtime 8:30 PM",
                    dailyRoutine = routine,
                    onWake = { woke = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ambient_clock_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ambient_clock_time")
            .assertIsDisplayed()
            .assertTextContains("07:45 PM")
        composeTestRule.onNodeWithTag("ambient_family_message_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Story time at 8 PM!").assertIsDisplayed()
        composeTestRule.onNodeWithText("5-day balanced streak").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ambient_clock_overlay").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Tapping ambient clock must wake launcher", woke)
    }

    @Test
    fun `daily routine strip displays chore progress and balanced viewing streak badge`() {
        var openedChores = false
        val routine = com.example.ui.DailyRoutineSummary(
            choresCompletedToday = 1,
            totalChores = 4,
            balancedViewingStreakDays = 3
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.DailyRoutineStrip(
                    routine = routine,
                    onOpenChoreBonus = { openedChores = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("daily_routine_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("viewing_streak_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("3-day balanced streak").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chore_progress_pill")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue("Clicking chore progress pill must open ChoreBonusDialog", openedChores)
    }

    @Test
    fun `parental settings exposes sprint 8 kid profiles manager and ambient idle clock settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LauncherRepository(context, db.launcherDao())
            runBlocking {
                val current = repo.getSettings()
                repo.updateSettings(current.copy(hasCompletedOnboarding = true))
                repo.ensureDefaultKidProfile()
            }
            val vm = LauncherViewModel(repo)

            composeTestRule.setContent {
                MyApplicationTheme(darkTheme = true) {
                    ParentalSettingsScreen(
                        viewModel = vm,
                        onCloseSettings = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 10_000L) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value is LauncherUiState.Success
            }
            composeTestRule.waitForIdle()

            // Display & Theme tab -> Ambient Idle Clock toggle & family notice message input
            composeTestRule.onNodeWithTag("settings_tab_theme_appearance")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("ambient_clock_toggle")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("ambient_message_input")
                .performScrollTo()
                .assertIsDisplayed()

            // Security & Profile tab -> Multi-Child Profile Manager inputs
            composeTestRule.onNodeWithTag("settings_tab_pin_configuration")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("security_lazy_column")
                .performScrollToNode(androidx.compose.ui.test.hasTestTag("add_kid_profile_name_input"))
            composeTestRule.onNodeWithTag("add_kid_profile_name_input")
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("security_lazy_column")
                .performScrollToNode(androidx.compose.ui.test.hasTestTag("add_kid_profile_button"))
            composeTestRule.onNodeWithTag("add_kid_profile_button")
                .assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun `profile editor dialog updates name and per-child blocked apps list`() {
        var savedName = ""
        var savedBlocked = emptySet<String>()
        val profile = com.example.data.KidProfile(
            id = 2,
            name = "Maya",
            avatarColorKey = "EMERALD",
            dailyLimitMinutes = 45,
            bedtimeStartHour = 20,
            blockedPackagesCsv = "com.video.old"
        )
        val apps = listOf(
            com.example.data.AppRestriction("com.video.old", "Old Video", category = "Streaming"),
            com.example.data.AppRestriction("com.game.new", "Space Game", category = "Games")
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.ParentalProfileEditorDialog(
                    profile = profile,
                    availableApps = apps,
                    use24HourClock = false,
                    onDismiss = {},
                    onSave = { name, _, _, _, _, _, blocked ->
                        savedName = name
                        savedBlocked = blocked
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_app_toggle_com.game.new")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("profile_editor_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Maya", savedName)
        assertEquals(setOf("com.video.old", "com.game.new"), savedBlocked)
    }

    @Test
    fun `ambient clock night dim mode shows badge and scheduled note header`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.ui.HomeAmbientClockScreen(
                    currentTime = "09:15 PM",
                    profileName = "Alex",
                    avatarColorKey = "INDIGO",
                    familyMessage = "Sweet dreams soon!",
                    messageHeader = "EVENING NOTE",
                    bedtimeLabel = "Bedtime 9:00 PM",
                    dailyRoutine = com.example.ui.DailyRoutineSummary(),
                    burnInDriftEnabled = true,
                    isNightDimActive = true,
                    onWake = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ambient_night_mode_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ambient_family_note_header")
            .assertIsDisplayed()
            .assertTextContains("EVENING NOTE")
        composeTestRule.onNodeWithText("Sweet dreams soon!").assertIsDisplayed()
    }

    @Test
    fun `parental settings exposes sprint 9 ambient drift, night dim, and scheduled note inputs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LauncherRepository(context, db.launcherDao())
            runBlocking {
                val current = repo.getSettings()
                repo.updateSettings(current.copy(hasCompletedOnboarding = true))
                repo.ensureDefaultKidProfile()
            }
            val vm = LauncherViewModel(repo)

            composeTestRule.setContent {
                MyApplicationTheme(darkTheme = true) {
                    ParentalSettingsScreen(
                        viewModel = vm,
                        onCloseSettings = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 10_000L) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value is LauncherUiState.Success
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("settings_tab_theme_appearance")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("ambient_drift_toggle")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("ambient_night_dim_toggle")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("ambient_msg_morning")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("ambient_msg_evening")
                .performScrollTo()
                .assertIsDisplayed()
        } finally {
            db.close()
        }
    }
}
