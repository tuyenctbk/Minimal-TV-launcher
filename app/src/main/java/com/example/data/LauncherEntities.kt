package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "parental_settings")
data class ParentalSettings(
    @PrimaryKey val id: Int = 0,
    val profileName: String = "",
    val pin: String = "0000",
    val recoveryEmail: String = "",
    val dailyLimitMinutes: Int = 60, // 0 for unlimited
    val bedtimeStartHour: Int = 21,  // 9 PM
    val bedtimeStartMinute: Int = 0,
    val bedtimeEndHour: Int = 6,     // 6 AM
    val bedtimeEndMinute: Int = 0,
    val usageTodayMs: Long = 0,
    val lastActiveTimestamp: Long = System.currentTimeMillis(),
    val lastActiveDate: String = "", // format: YYYY-MM-DD
    val themeMode: String = "DARK",  // "DARK" or "LIGHT"
    val appLaunchCount: Int = 0,
    val hasRatedApp: Boolean = false,
    val hasSharedApp: Boolean = false,
    val hasDismissedRatingPrompt: Boolean = false,
    val hasDismissedSharePrompt: Boolean = false,
    val nextPromptLaunchThreshold: Int = 30,
    val hasCompletedOnboarding: Boolean = false,
    val lastPromptTimestampMs: Long = 0L,
    val securityQuestion: String = "",
    val securityAnswerHash: String = "",
    val parentAutoLockMinutes: Int = 15, // 0 for manual lock only
    val bedtimeEnabled: Boolean = true,
    val weekendBedtimeEnabled: Boolean = false,
    val weekendBedtimeStartHour: Int = 22, // 10 PM Fri/Sat nights
    val weekendBedtimeEndHour: Int = 8,    // 8 AM Sat/Sun mornings
    val weekendDailyLimitEnabled: Boolean = false,
    val weekendDailyLimitMinutes: Int = 120,
    val gridDensity: String = "COMFORTABLE", // "COMPACT", "COMFORTABLE", "LARGE"
    val appSortOrder: String = "AZ",         // "AZ", "MOST_USED"
    val use24HourClock: Boolean = false,
    val isTvPaused: Boolean = false,
    val accentTheme: String = "INDIGO",      // "INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE"
    val wallpaperPreset: String = "MINIMAL", // "MINIMAL", "TWILIGHT", "OCEAN_GLOW", "FOREST_NIGHT"
    val pauseUntilTimestampMs: Long = 0L,    // 0L = indefinite manual pause; >0L = auto-resume epoch ms
    val isHomeworkMode: Boolean = false,     // Educational-only filter lock in Kid Mode
    val bedtimeCustomMessage: String = "",   // Custom lock message during bedtime
    val morningAlarmLockEnabled: Boolean = false, // Lock non-alarm apps until morning alarm time
    val morningAlarmHour: Int = 7,           // Morning alarm hour (default 7 AM)
    val morningAlarmMinute: Int = 0,         // Morning alarm minute
    val morningAlarmCustomMessage: String = "", // Custom message during morning alarm lock
    val bedtimeWindDownEnabled: Boolean = true, // Gradual warm dim & warning before bedtime
    val bedtimeWindDownMinutes: Int = 15,    // Lead-in minutes before bedtime (10, 15, 20, 30)
    val homeLayoutMode: String = "ROWS",     // "ROWS" (category rows) or "GRID" (classic grid)
    val showRecentlyUsedRow: Boolean = true, // Show Recently Used apps strip on home screen
    val activeProfileId: Int = 0,            // Currently active KidProfile id
    val ambientClockEnabled: Boolean = true, // Ambient living-room idle clock overlay
    val ambientIdleMinutes: Int = 5,         // 0 = manual only; >0 = auto-start after N idle minutes
    val ambientFamilyMessage: String = "",   // Fallback family notice board message on ambient clock
    val ambientBurnInDriftEnabled: Boolean = true, // Subtle OLED pixel drift on ambient clock
    val ambientNightDimEnabled: Boolean = true,    // Dimmer low-light night palette during evening/bedtime
    val ambientMorningMessage: String = "",        // 5:00 - 11:59 scheduled ambient note
    val ambientAfternoonMessage: String = "",      // 12:00 - 17:59 scheduled ambient note
    val ambientEveningMessage: String = ""         // 18:00 - 4:59 scheduled ambient note
)

@Entity(tableName = "kid_profiles")
data class KidProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val avatarColorKey: String = "INDIGO", // "INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE"
    val dailyLimitMinutes: Int = 60,
    val weekendDailyLimitEnabled: Boolean = false,
    val weekendDailyLimitMinutes: Int = 120,
    val bedtimeEnabled: Boolean = true,
    val bedtimeStartHour: Int = 21,
    val bedtimeEndHour: Int = 6,
    val weekendBedtimeEnabled: Boolean = false,
    val weekendBedtimeStartHour: Int = 22,
    val weekendBedtimeEndHour: Int = 8,
    val usageTodayMs: Long = 0L,
    val lastActiveDate: String = "",
    val isActive: Boolean = false,
    val blockedPackagesCsv: String = "" // Comma-separated blocked package names for this child profile
)

fun parseBlockedPackages(csv: String): Set<String> {
    if (csv.isBlank()) return emptySet()
    return csv.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
}

fun encodeBlockedPackages(packages: Set<String>): String {
    return packages
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()
        .joinToString(",")
}

@Entity(tableName = "chore_rewards")
data class ChoreReward(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val bonusMinutes: Int = 15,
    val lastAwardedDate: String = "", // format: YYYY-MM-DD
    val profileId: Int = 0            // 0 = shared across all kids; >0 = assigned to specific KidProfile
)

@Entity(tableName = "app_restrictions")
data class AppRestriction(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isBlocked: Boolean = false,
    val launchCount: Int = 0,
    val category: String = "Other", // "Games", "Educational", "Streaming", "Productivity", "Other"
    val isPinned: Boolean = false,
    val dailyLimitMinutes: Int = 0, // 0 = unlimited
    val usageTodayMs: Long = 0L,
    val lastUsageDate: String = ""
)

@Entity(tableName = "launch_logs")
data class LaunchLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_usage_history")
data class DailyUsageRecord(
    @PrimaryKey val dateKey: String, // format: YYYY-MM-DD
    val usageMs: Long = 0L
)

@Dao
interface LauncherDao {
    @Query("SELECT * FROM parental_settings WHERE id = 0")
    fun getSettingsFlow(): Flow<ParentalSettings?>

    @Query("SELECT * FROM parental_settings WHERE id = 0")
    suspend fun getSettings(): ParentalSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: ParentalSettings)

    // App Restrictions
    @Query("SELECT * FROM app_restrictions")
    fun getAllAppRestrictionsFlow(): Flow<List<AppRestriction>>

    @Query("SELECT * FROM app_restrictions")
    suspend fun getAllAppRestrictions(): List<AppRestriction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppRestriction(restriction: AppRestriction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppRestrictions(restrictions: List<AppRestriction>)

    @Query("UPDATE app_restrictions SET isBlocked = :isBlocked WHERE packageName = :packageName")
    suspend fun updateAppBlockedStatus(packageName: String, isBlocked: Boolean)

    @Query("UPDATE app_restrictions SET isPinned = :isPinned WHERE packageName = :packageName")
    suspend fun updateAppPinnedStatus(packageName: String, isPinned: Boolean)

    @Query("UPDATE app_restrictions SET category = :category WHERE packageName = :packageName")
    suspend fun updateAppCategory(packageName: String, category: String)

    @Query("UPDATE app_restrictions SET isBlocked = :isBlocked WHERE category = :category")
    suspend fun updateCategoryBlockedStatus(category: String, isBlocked: Boolean)

    @Query("UPDATE app_restrictions SET dailyLimitMinutes = :dailyLimitMinutes WHERE packageName = :packageName")
    suspend fun updateAppDailyLimit(packageName: String, dailyLimitMinutes: Int)

    @Query("UPDATE app_restrictions SET usageTodayMs = :usageTodayMs, lastUsageDate = :lastUsageDate WHERE packageName = :packageName")
    suspend fun updateAppUsage(packageName: String, usageTodayMs: Long, lastUsageDate: String)

    @Query("UPDATE app_restrictions SET usageTodayMs = 0, lastUsageDate = :lastUsageDate")
    suspend fun resetAllAppDailyUsage(lastUsageDate: String)

    @Query("UPDATE app_restrictions SET launchCount = launchCount + 1 WHERE packageName = :packageName")
    suspend fun incrementLaunchCount(packageName: String)

    @Query("UPDATE app_restrictions SET launchCount = 0")
    suspend fun resetAllLaunchCounts()

    @Query("DELETE FROM app_restrictions WHERE packageName = :packageName")
    suspend fun deleteAppRestriction(packageName: String)

    @Query("DELETE FROM app_restrictions WHERE packageName IN (:packageNames)")
    suspend fun deleteAppRestrictions(packageNames: List<String>)

    @Query("UPDATE parental_settings SET usageTodayMs = 0 WHERE id = 0")
    suspend fun resetTodayUsage()

    // Launch Logs
    @Query("SELECT * FROM launch_logs ORDER BY timestamp DESC LIMIT 50")
    fun getRecentLogsFlow(): Flow<List<LaunchLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaunchLog(log: LaunchLog)

    @Query("DELETE FROM launch_logs WHERE id = :logId")
    suspend fun deleteLaunchLog(logId: Int)

    @Query("DELETE FROM launch_logs")
    suspend fun clearLaunchLogs()

    // 7-Day Daily Usage History
    @Query("SELECT * FROM daily_usage_history ORDER BY dateKey DESC LIMIT 7")
    fun getLast7DaysUsageFlow(): Flow<List<DailyUsageRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyUsage(record: DailyUsageRecord)

    @Query("DELETE FROM daily_usage_history")
    suspend fun clearDailyUsageHistory()

    // Chore & Reading Bonus Rewards
    @Query("SELECT * FROM chore_rewards ORDER BY id ASC")
    fun getAllChoreRewardsFlow(): Flow<List<ChoreReward>>

    @Query("SELECT * FROM chore_rewards ORDER BY id ASC")
    suspend fun getAllChoreRewards(): List<ChoreReward>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChoreReward(chore: ChoreReward)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChoreRewards(chores: List<ChoreReward>)

    @Query("UPDATE chore_rewards SET lastAwardedDate = :dateKey WHERE id = :choreId")
    suspend fun markChoreAwarded(choreId: Int, dateKey: String)

    @Query("DELETE FROM chore_rewards WHERE id = :choreId")
    suspend fun deleteChoreReward(choreId: Int)

    @Query("UPDATE chore_rewards SET profileId = 0 WHERE profileId = :profileId")
    suspend fun resetChoreProfileAssignments(profileId: Int)

    @Query("DELETE FROM chore_rewards")
    suspend fun clearChoreRewards()

    // Multi-Child Profiles
    @Query("SELECT * FROM kid_profiles ORDER BY id ASC")
    fun getAllKidProfilesFlow(): Flow<List<KidProfile>>

    @Query("SELECT * FROM kid_profiles ORDER BY id ASC")
    suspend fun getAllKidProfiles(): List<KidProfile>

    @Query("SELECT * FROM kid_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getKidProfileById(profileId: Int): KidProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKidProfile(profile: KidProfile): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKidProfiles(profiles: List<KidProfile>)

    @Query("UPDATE kid_profiles SET isActive = 0")
    suspend fun clearActiveKidProfiles()

    @Query("UPDATE kid_profiles SET isActive = 1 WHERE id = :profileId")
    suspend fun setActiveKidProfile(profileId: Int)

    @Query("DELETE FROM kid_profiles WHERE id = :profileId")
    suspend fun deleteKidProfile(profileId: Int)

    @Query("DELETE FROM kid_profiles")
    suspend fun clearKidProfiles()
}

@Database(
    entities = [
        ParentalSettings::class,
        AppRestriction::class,
        LaunchLog::class,
        DailyUsageRecord::class,
        ChoreReward::class,
        KidProfile::class
    ],
    version = 13,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        private fun SupportSQLiteDatabase.hasColumn(tableName: String, columnName: String): Boolean {
            query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex == -1) return false
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex).equals(columnName, ignoreCase = true)) {
                        return true
                    }
                }
            }
            return false
        }

        private fun SupportSQLiteDatabase.addColumnIfMissing(
            tableName: String,
            columnName: String,
            columnDefinition: String
        ) {
            if (!hasColumn(tableName, columnName)) {
                execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $columnDefinition")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "hasCompletedOnboarding",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "lastPromptTimestampMs",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE parental_settings SET nextPromptLaunchThreshold = MAX(nextPromptLaunchThreshold, appLaunchCount + 25)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "securityQuestion",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "securityAnswerHash",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "parentAutoLockMinutes",
                    "INTEGER NOT NULL DEFAULT 15"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "bedtimeEnabled",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "weekendBedtimeEnabled",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "weekendBedtimeStartHour",
                    "INTEGER NOT NULL DEFAULT 22"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "weekendBedtimeEndHour",
                    "INTEGER NOT NULL DEFAULT 8"
                )
                db.addColumnIfMissing(
                    "app_restrictions",
                    "isPinned",
                    "INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_usage_history` (`dateKey` TEXT NOT NULL, `usageMs` INTEGER NOT NULL, PRIMARY KEY(`dateKey`))"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "weekendDailyLimitEnabled",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "weekendDailyLimitMinutes",
                    "INTEGER NOT NULL DEFAULT 120"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "gridDensity",
                    "TEXT NOT NULL DEFAULT 'COMFORTABLE'"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "appSortOrder",
                    "TEXT NOT NULL DEFAULT 'AZ'"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "use24HourClock",
                    "INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "isTvPaused",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "accentTheme",
                    "TEXT NOT NULL DEFAULT 'INDIGO'"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "wallpaperPreset",
                    "TEXT NOT NULL DEFAULT 'MINIMAL'"
                )
                db.addColumnIfMissing(
                    "app_restrictions",
                    "dailyLimitMinutes",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "app_restrictions",
                    "usageTodayMs",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "app_restrictions",
                    "lastUsageDate",
                    "TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "pauseUntilTimestampMs",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "isHomeworkMode",
                    "INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "bedtimeCustomMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "morningAlarmLockEnabled",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "morningAlarmHour",
                    "INTEGER NOT NULL DEFAULT 7"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "morningAlarmMinute",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "morningAlarmCustomMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "bedtimeWindDownEnabled",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "bedtimeWindDownMinutes",
                    "INTEGER NOT NULL DEFAULT 15"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "homeLayoutMode",
                    "TEXT NOT NULL DEFAULT 'ROWS'"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "showRecentlyUsedRow",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chore_rewards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `bonusMinutes` INTEGER NOT NULL, `lastAwardedDate` TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "parental_settings",
                    "activeProfileId",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientClockEnabled",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientIdleMinutes",
                    "INTEGER NOT NULL DEFAULT 5"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientFamilyMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `kid_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `avatarColorKey` TEXT NOT NULL, `dailyLimitMinutes` INTEGER NOT NULL, `weekendDailyLimitEnabled` INTEGER NOT NULL, `weekendDailyLimitMinutes` INTEGER NOT NULL, `bedtimeEnabled` INTEGER NOT NULL, `bedtimeStartHour` INTEGER NOT NULL, `bedtimeEndHour` INTEGER NOT NULL, `weekendBedtimeEnabled` INTEGER NOT NULL, `weekendBedtimeStartHour` INTEGER NOT NULL, `weekendBedtimeEndHour` INTEGER NOT NULL, `usageTodayMs` INTEGER NOT NULL, `lastActiveDate` TEXT NOT NULL, `isActive` INTEGER NOT NULL)"
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.addColumnIfMissing(
                    "kid_profiles",
                    "blockedPackagesCsv",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "chore_rewards",
                    "profileId",
                    "INTEGER NOT NULL DEFAULT 0"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientBurnInDriftEnabled",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientNightDimEnabled",
                    "INTEGER NOT NULL DEFAULT 1"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientMorningMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientAfternoonMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
                db.addColumnIfMissing(
                    "parental_settings",
                    "ambientEveningMessage",
                    "TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "tv_launcher_parental_db"
                )
                    .addMigrations(
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
