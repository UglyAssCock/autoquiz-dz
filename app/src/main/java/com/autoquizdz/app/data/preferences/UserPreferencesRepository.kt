package com.autoquizdz.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.autoQuizDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "autoquiz_dz_user_prefs"
)

enum class ThemeMode(val key: String, val labelAr: String) {
    SYSTEM("SYSTEM", "تلقائي حسب النظام"),
    LIGHT("LIGHT", "فاتح"),
    DARK("DARK", "داكن");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

enum class FontScaleMode(val key: String, val labelAr: String, val multiplier: Float) {
    SMALL("SMALL", "صغير", 0.92f),
    NORMAL("NORMAL", "عادي", 1.0f),
    LARGE("LARGE", "كبير", 1.12f);

    companion object {
        fun fromKey(raw: String?): FontScaleMode =
            entries.firstOrNull { it.key == raw } ?: NORMAL
    }
}

data class UserLevelInfo(
    val levelNumber: Int,
    val titleAr: String,
    val minXp: Int,
    val nextLevelXp: Int,
    val progressInLevel: Float,
)

data class UserSettingsAndProfile(
    val isLoaded: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val exitConfirmationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val voiceTtsEnabled: Boolean = true,
    val showFrenchTerms: Boolean = true,
    val fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    val username: String = "مترشح رخصة السياقة",
    val avatarIndex: Int = 0,
    val xpPoints: Int = 0,
    val dailyStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDate: String = "",
    val dailyGoalQuestions: Int = 20,
    val bonusHintsCount: Int = 2,
    val bonusExamUnlockedUntilDate: String = "",
) {
    val levelInfo: UserLevelInfo
        get() = computeLevel(xpPoints)

    companion object {
        // 6 exact levels required: 1. مبتدئ 2. متعلم 3. متدرب 4. متمكن 5. خبير 6. محترف
        private val LEVELS = listOf(
            Triple(1, "مبتدئ", 0),
            Triple(2, "متعلم", 250),
            Triple(3, "متدرب", 650),
            Triple(4, "متمكن", 1300),
            Triple(5, "خبير", 2300),
            Triple(6, "محترف", 3800),
        )

        fun computeLevel(xp: Int): UserLevelInfo {
            val safeXp = xp.coerceAtLeast(0)
            var idx = 0
            for (i in LEVELS.indices) {
                if (safeXp >= LEVELS[i].third) idx = i
            }
            val current = LEVELS[idx]
            val nextXp = if (idx < LEVELS.lastIndex) LEVELS[idx + 1].third else (current.third + 1500)
            val span = (nextXp - current.third).coerceAtLeast(1)
            val prog = ((safeXp - current.third).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            return UserLevelInfo(
                levelNumber = current.first,
                titleAr = current.second,
                minXp = current.third,
                nextLevelXp = nextXp,
                progressInLevel = prog,
            )
        }
    }
}

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.autoQuizDataStore)

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EXIT_CONFIRMATION = booleanPreferencesKey("exit_confirmation_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val VOICE_TTS_ENABLED = booleanPreferencesKey("voice_tts_enabled")
        val SHOW_FRENCH_TERMS = booleanPreferencesKey("show_french_terms")
        val FONT_SCALE = stringPreferencesKey("font_scale_mode")
        val USERNAME = stringPreferencesKey("username")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val XP_POINTS = intPreferencesKey("xp_points")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
        val DAILY_GOAL_Q = intPreferencesKey("daily_goal_questions")
        val BONUS_HINTS = intPreferencesKey("bonus_hints_count")
        val BONUS_UNLOCK_DATE = stringPreferencesKey("bonus_unlock_date")
    }

    val settingsFlow: Flow<UserSettingsAndProfile> = dataStore.data.map { prefs ->
        UserSettingsAndProfile(
            isLoaded = true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            exitConfirmationEnabled = prefs[Keys.EXIT_CONFIRMATION] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            voiceTtsEnabled = prefs[Keys.VOICE_TTS_ENABLED] ?: true,
            showFrenchTerms = prefs[Keys.SHOW_FRENCH_TERMS] ?: true,
            fontScaleMode = FontScaleMode.fromKey(prefs[Keys.FONT_SCALE]),
            username = prefs[Keys.USERNAME] ?: "مترشح رخصة السياقة",
            avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
            xpPoints = prefs[Keys.XP_POINTS] ?: 0,
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            lastActiveDate = prefs[Keys.LAST_ACTIVE_DATE] ?: "",
            dailyGoalQuestions = prefs[Keys.DAILY_GOAL_Q] ?: 20,
            bonusHintsCount = prefs[Keys.BONUS_HINTS] ?: 2,
            bonusExamUnlockedUntilDate = prefs[Keys.BONUS_UNLOCK_DATE] ?: "",
        )
    }

    suspend fun completeOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = true }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setExitConfirmationEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.EXIT_CONFIRMATION] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVoiceTtsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VOICE_TTS_ENABLED] = enabled }
    }

    suspend fun setShowFrenchTerms(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_FRENCH_TERMS] = enabled }
    }

    suspend fun setFontScaleMode(mode: FontScaleMode) {
        dataStore.edit { it[Keys.FONT_SCALE] = mode.key }
    }

    suspend fun updateProfile(username: String, avatarIndex: Int, dailyGoal: Int) {
        val cleanName = username.trim().ifBlank { "مترشح رخصة السياقة" }
        dataStore.edit {
            it[Keys.USERNAME] = cleanName
            it[Keys.AVATAR_INDEX] = avatarIndex.coerceIn(0, 5)
            it[Keys.DAILY_GOAL_Q] = dailyGoal.coerceIn(10, 100)
        }
    }

    suspend fun addXpAndRecordActivity(xpDelta: Int, todayDate: String = todayKey()): Int {
        var newStreakResult = 1
        dataStore.edit { prefs ->
            val currentXp = prefs[Keys.XP_POINTS] ?: 0
            prefs[Keys.XP_POINTS] = (currentXp + xpDelta.coerceAtLeast(0))

            val prevDate = prefs[Keys.LAST_ACTIVE_DATE] ?: ""
            val curStreak = prefs[Keys.DAILY_STREAK] ?: 0
            val best = prefs[Keys.BEST_STREAK] ?: 0

            val updatedStreak = when {
                prevDate == todayDate -> curStreak.coerceAtLeast(1)
                prevDate == yesterdayKey(todayDate) -> curStreak + 1
                else -> 1
            }
            newStreakResult = updatedStreak
            prefs[Keys.DAILY_STREAK] = updatedStreak
            if (updatedStreak > best) {
                prefs[Keys.BEST_STREAK] = updatedStreak
            }
            prefs[Keys.LAST_ACTIVE_DATE] = todayDate
        }
        return newStreakResult
    }

    suspend fun grantRewardedBonus(extraHints: Int = 3, extraXp: Int = 40) {
        val today = todayKey()
        dataStore.edit { prefs ->
            prefs[Keys.BONUS_HINTS] = (prefs[Keys.BONUS_HINTS] ?: 0) + extraHints
            prefs[Keys.BONUS_UNLOCK_DATE] = today
            prefs[Keys.XP_POINTS] = (prefs[Keys.XP_POINTS] ?: 0) + extraXp
        }
    }

    suspend fun consumeHintIfAvailable(): Boolean {
        var consumed = false
        dataStore.edit { prefs ->
            val cur = prefs[Keys.BONUS_HINTS] ?: 0
            if (cur > 0) {
                prefs[Keys.BONUS_HINTS] = cur - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun resetLearningStatsKeepAppearance() {
        dataStore.edit { prefs ->
            prefs[Keys.XP_POINTS] = 0
            prefs[Keys.DAILY_STREAK] = 0
            prefs[Keys.BEST_STREAK] = 0
            prefs[Keys.LAST_ACTIVE_DATE] = ""
            prefs[Keys.BONUS_HINTS] = 2
            prefs[Keys.BONUS_UNLOCK_DATE] = ""
        }
    }

    companion object {
        fun todayKey(date: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

        fun yesterdayKey(todayStr: String): String {
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val parsed = fmt.parse(todayStr) ?: return ""
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                fmt.format(cal.time)
            } catch (_: Exception) {
                ""
            }
        }
    }
}
