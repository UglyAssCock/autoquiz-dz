package com.autoquizdz.app

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.autoquizdz.app.ads.AdManager
import com.autoquizdz.app.data.local.AssetDatabaseSeeder
import com.autoquizdz.app.data.local.AutoQuizDatabase
import com.autoquizdz.app.data.preferences.ThemeMode
import com.autoquizdz.app.data.preferences.UserPreferencesRepository
import com.autoquizdz.app.data.preferences.UserSettingsAndProfile
import com.autoquizdz.app.data.repository.AutoQuizRepository
import com.autoquizdz.app.data.repository.CategoryCatalog
import com.autoquizdz.app.data.repository.QuizModeType
import com.autoquizdz.app.ui.screens.SimulatorMode
import com.autoquizdz.app.ui.screens.SimulatorScenariosCatalog
import com.autoquizdz.app.ui.screens.buildGooglePlayUris
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutoQuizVerificationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: AutoQuizDatabase
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var repository: AutoQuizRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AutoQuizDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dsFile = tempFolder.newFile("test_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()),
            produceFile = { dsFile }
        )
        prefsRepo = UserPreferencesRepository(dataStore)
        repository = AutoQuizRepository(context, db.appDao(), prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testFirstLaunchDefaults_Onboarding_ThreeWayTheme_And_ExitConfirmation() = runBlocking {
        // 1. Verify first installation defaults
        val initial = prefsRepo.settingsFlow.first()
        assertFalse("Onboarding must default to false on first install", initial.onboardingCompleted)
        assertEquals("Theme must default to System Default", ThemeMode.SYSTEM, initial.themeMode)
        assertTrue("Exit confirmation must default to ON (true)", initial.exitConfirmationEnabled)

        // 2. Test three-way theme selector immediate updates
        prefsRepo.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, prefsRepo.settingsFlow.first().themeMode)
        prefsRepo.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, prefsRepo.settingsFlow.first().themeMode)
        prefsRepo.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, prefsRepo.settingsFlow.first().themeMode)

        // 3. Test Exit Confirmation toggle ON -> OFF -> ON
        prefsRepo.setExitConfirmationEnabled(false)
        assertFalse(prefsRepo.settingsFlow.first().exitConfirmationEnabled)
        prefsRepo.setExitConfirmationEnabled(true)
        assertTrue(prefsRepo.settingsFlow.first().exitConfirmationEnabled)

        // 4. Test Onboarding completion persistence
        prefsRepo.completeOnboarding()
        assertTrue(prefsRepo.settingsFlow.first().onboardingCompleted)
    }

    @Test
    fun testDatabaseSeeding_1000PlusUniqueQuestions_120Signs_24Lessons_And_Persistence() = runBlocking {
        repository.initializeDatabase()

        val questions = db.appDao().getAllQuestions()
        assertTrue("Expected >= 1000 questions, got ${questions.size}", questions.size >= 1000)

        // Verify zero duplicate question texts and valid options/answers
        val uniqueTexts = questions.map { it.questionAr }.toSet()
        assertEquals("Every question must be 100% distinct", questions.size, uniqueTexts.size)
        for (q in questions) {
            val opts = q.optionsList()
            assertTrue("Question ${q.id} must have 3 or 4 options", opts.size in 3..4)
            assertTrue("Question ${q.id} correctIndex out of range", q.correctIndex in opts.indices)
            assertTrue("Question ${q.id} explanation must not be blank", q.explanationAr.isNotBlank())
        }

        // Verify all 15 question categories are populated
        val qCats = questions.map { it.category }.toSet()
        assertEquals(15, CategoryCatalog.questionCategoryNamesAr.keys.intersect(qCats).size)

        // Verify 120 signs across all 12 sign categories
        val signs = db.appDao().getAllSigns()
        assertEquals(120, signs.size)
        val signCats = signs.map { it.category }.toSet()
        assertEquals(12, signCats.size)

        // Verify 24 structured lessons across beginner, intermediate, advanced
        val lessons = db.appDao().getAllLessons()
        assertEquals(24, lessons.size)
        assertEquals(setOf("مبتدئ", "متوسط", "متقدم"), lessons.map { it.level }.toSet())

        // Verify 16 road situations & static guides
        val situations = db.appDao().observeAllSituations().first()
        assertEquals(16, situations.size)
        val guides = AssetDatabaseSeeder.loadStaticGuides(context)
        assertTrue(guides.terms.size >= 60)
        assertEquals(8, guides.licenceGuide.size)
        assertEquals(6, guides.violationsGuide.size)

        // Verify idempotent re-seeding preserves user lesson completion
        repository.toggleLessonCompleted(1, true)
        AssetDatabaseSeeder.ensureSeeded(context, db.appDao())
        assertTrue("Re-seeding must preserve completed lesson state", db.appDao().getLessonById(1)!!.isCompleted)
    }

    @Test
    fun testAll16QuizModes_WrongAnswers_DailyChallengeAntiDuplicate_And_Levels() = runBlocking {
        repository.initializeDatabase()

        // Every quiz mode must return non-empty questions
        for (mode in QuizModeType.entries) {
            val qs = repository.buildQuizQuestions(
                mode = mode,
                lessonId = 1,
                difficulty = "متوسط",
                todayDateKey = "2026-12-13"
            )
            assertTrue("Quiz mode ${mode.key} returned empty questions", qs.isNotEmpty())
        }

        // Complete Daily Challenge with 1 wrong answer and 9 right answers
        val dailyQs = repository.buildQuizQuestions(QuizModeType.DAILY_CHALLENGE, todayDateKey = "2026-12-13")
        assertEquals(10, dailyQs.size)
        val answersMap = dailyQs.mapIndexed { idx, q ->
            val choice = if (idx == 0) (q.correctIndex + 1) % q.optionsList().size else q.correctIndex
            q.id to choice
        }.toMap()

        val res1 = repository.completeQuizSession(
            mode = QuizModeType.DAILY_CHALLENGE,
            questions = dailyQs,
            selectedAnswers = answersMap,
            durationSeconds = 95,
            todayDateKey = "2026-12-13"
        )
        assertEquals(90, res1.scorePercent)
        assertEquals(1, db.appDao().getWrongQuestionsForQuiz().size)

        val xpAfterFirstDaily = prefsRepo.settingsFlow.first().xpPoints
        assertTrue("XP must be awarded on first daily challenge completion", xpAfterFirstDaily > 0)

        // Repeating Daily Challenge on the SAME date with same score must NOT award duplicate daily XP
        repository.completeQuizSession(
            mode = QuizModeType.DAILY_CHALLENGE,
            questions = dailyQs,
            selectedAnswers = answersMap,
            durationSeconds = 60,
            todayDateKey = "2026-12-13"
        )
        val xpAfterDuplicateDaily = prefsRepo.settingsFlow.first().xpPoints
        assertEquals("Daily challenge must prevent duplicate XP rewards on the same day", xpAfterFirstDaily, xpAfterDuplicateDaily)

        // Scoring 100% on a Daily Challenge replay awards ONLY the 'perfect_score' badge (+250 XP) and 0 duplicate daily XP
        repository.completeQuizSession(
            mode = QuizModeType.DAILY_CHALLENGE,
            questions = dailyQs,
            selectedAnswers = dailyQs.associate { it.id to it.correctIndex },
            durationSeconds = 55,
            todayDateKey = "2026-12-13"
        )
        assertEquals(xpAfterFirstDaily + 250, prefsRepo.settingsFlow.first().xpPoints)

        // Verify 6 user levels mapping
        assertEquals("مبتدئ", UserSettingsAndProfile.computeLevel(0).titleAr)
        assertEquals("متعلم", UserSettingsAndProfile.computeLevel(300).titleAr)
        assertEquals("متدرب", UserSettingsAndProfile.computeLevel(700).titleAr)
        assertEquals("متمكن", UserSettingsAndProfile.computeLevel(1500).titleAr)
        assertEquals("خبير", UserSettingsAndProfile.computeLevel(2500).titleAr)
        assertEquals("محترف", UserSettingsAndProfile.computeLevel(4000).titleAr)
    }

    @Test
    fun testGooglePlayRatingUris_AdMobIds_Simulator_And_OfflineAiTeacher() = runBlocking {
        repository.initializeDatabase()

        // 1. Google Play market:// and HTTPS fallback URIs use actual package name
        val (marketUri, webUri) = buildGooglePlayUris(context.packageName)
        assertEquals("market://details?id=com.autoquizdz.app", marketUri.toString())
        assertEquals("https://play.google.com/store/apps/details?id=com.autoquizdz.app", webUri.toString())

        // 2. Verify exact supplied AdMob production constants
        assertEquals("ca-app-pub-7333057565331280~6709635034", AdManager.SUPPLIED_APP_ID)
        assertEquals("ca-app-pub-7333057565331280/9885307761", AdManager.SUPPLIED_BANNER_UNIT_ID)
        assertEquals("ca-app-pub-7333057565331280/8649402661", AdManager.SUPPLIED_INTERSTITIAL_UNIT_ID)
        assertEquals("ca-app-pub-7333057565331280/5905700152", AdManager.SUPPLIED_REWARDED_UNIT_ID)
        assertEquals("ca-app-pub-7333057565331280/5995319164", AdManager.SUPPLIED_APP_OPEN_UNIT_ID)

        // 3. Verify Simulator scenarios & modes
        assertEquals(6, SimulatorMode.entries.size)
        assertEquals(15, SimulatorScenariosCatalog.scenarios.size)
        repository.recordSimulatorRun("learning", 2, "الاقتراب من إشارة قف", 110, 120, 0, 3, 45)
        assertEquals(1, db.appDao().observeSimulatorResults().first().size)

        // 4. Verify Offline AI Driving Teacher answers Algerian rules accurately
        val roundaboutReply = repository.askAiDrivingTeacher("من له الأولوية في الدوار؟")
        assertTrue(roundaboutReply.legalRuleText.contains("أترك المرور"))
        val rainReply = repository.askAiDrivingTeacher("ما هي حدود السرعة في المطر؟")
        assertTrue(rainReply.legalRuleText.contains("80") && rainReply.legalRuleText.contains("100"))
    }

    @Test
    fun testGraphicsAssets_RealRoadSigns_RealCopDrawables_And_ZeroEmojisInContent() = runBlocking {
        repository.initializeDatabase()

        // 1. Verify all real traffic cop, top-down road scene, POV cockpit, and test graphics resolve cleanly
        val requiredDrawables = listOf(
            R.drawable.app_logo_badge,
            R.drawable.img_cop_arm_up,
            R.drawable.img_cop_front_stop,
            R.drawable.img_cop_profile_go,
            R.drawable.img_cop_slow_down,
            R.drawable.img_cop_pull_over,
            R.drawable.img_cop_night_baton,
            R.drawable.img_topdown_cross,
            R.drawable.img_topdown_roundabout,
            R.drawable.img_topdown_straight,
            R.drawable.img_ref_scene_cross_2cars,
            R.drawable.img_ref_scene_roundabout_2cars,
            R.drawable.img_pov_hero_preview,
            R.drawable.img_pov_dashboard_console,
            R.drawable.img_tests_header_car
        )
        for (resId in requiredDrawables) {
            assertNotEquals("Drawable resource ID must be valid", 0, resId)
            assertNotNull("Drawable resource $resId must load cleanly", context.getDrawable(resId))
        }

        // 2. Verify all 6 police officer traffic signs exist in database with PO_* graphic codes
        val policeSigns = db.appDao().getAllSigns().filter { it.visualCode.startsWith("PO_") }
        assertEquals(6, policeSigns.size)

        // 3. Verify zero emojis across all seeded questions, signs, lessons, and road situations
        val emojiRegex = Regex("[\\x{1F000}-\\x{1FAFF}\\u2600-\\u27BF\\uFE0F]")
        for (q in db.appDao().getAllQuestions()) {
            assertFalse("Emoji found in question ${q.id}", emojiRegex.containsMatchIn(q.questionAr))
            assertFalse("Emoji found in explanation ${q.id}", emojiRegex.containsMatchIn(q.explanationAr))
            q.optionsList().forEach { opt ->
                assertFalse("Emoji found in option of question ${q.id}", emojiRegex.containsMatchIn(opt))
            }
        }
        for (s in db.appDao().getAllSigns()) {
            assertFalse("Emoji found in sign ${s.id}", emojiRegex.containsMatchIn(s.nameAr + s.meaning + s.driverAction))
        }
        for (l in db.appDao().getAllLessons()) {
            assertFalse("Emoji found in lesson ${l.id}", emojiRegex.containsMatchIn(l.titleAr + l.summary + l.detailedExplanation))
        }
        for (sit in db.appDao().observeAllSituations().first()) {
            assertFalse("Emoji found in situation ${sit.id}", emojiRegex.containsMatchIn(sit.titleAr + sit.questionAr + sit.explanationAr))
        }
    }
}

