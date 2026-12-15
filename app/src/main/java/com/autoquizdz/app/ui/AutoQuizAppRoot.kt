package com.autoquizdz.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.autoquizdz.app.data.repository.QuizModeType
import com.autoquizdz.app.ui.screens.*
import com.autoquizdz.app.ui.theme.DzCrimson
import com.autoquizdz.app.viewmodel.AutoQuizViewModel
import kotlinx.coroutines.launch

enum class MainNavTab(val labelAr: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Default.Home),
    LEARNING("التعلم", Icons.Default.MenuBook),
    SIGNS("الإشارات", Icons.Default.Traffic),
    EXAMS("الاختبارات", Icons.Default.Quiz),
    PROFILE("حسابي", Icons.Default.Person),
}

private sealed interface SubRoute {
    data class LessonDetail(val lessonId: Int) : SubRoute
    data class SignDetail(val signId: String) : SubRoute
    data object CarSimulator : SubRoute
    data object RoadSituations : SubRoute
    data object WrongAnswers : SubRoute
    data object SmartRevision : SubRoute
    data object Favorites : SubRoute
    data object UniversalSearch : SubRoute
    data object Dictionary : SubRoute
    data object LicenceGuide : SubRoute
    data object ViolationsGuide : SubRoute
    data object AiTeacher : SubRoute
    data object Achievements : SubRoute
    data object Settings : SubRoute
}

@Composable
fun AutoQuizAppRoot(viewModel: AutoQuizViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val settings by viewModel.settingsState.collectAsState()
    val isDbReady by viewModel.isDatabaseReady.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val totalBankQuestions by viewModel.totalQuestionsInBank.collectAsState()
    val allSigns by viewModel.allSigns.collectAsState()
    val recentSigns by viewModel.recentSigns.collectAsState()
    val allLessons by viewModel.allLessons.collectAsState()
    val recentLessons by viewModel.recentLessons.collectAsState()
    val allSituations by viewModel.allSituations.collectAsState()
    val userAnswers by viewModel.allUserAnswers.collectAsState()
    val wrongQuestions by viewModel.wrongQuestions.collectAsState()
    val categoryAccuracy by viewModel.categoryAccuracy.collectAsState()
    val quizResults by viewModel.quizResults.collectAsState()
    val allBookmarks by viewModel.allBookmarks.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val todayChallenge by viewModel.todayChallenge.collectAsState()
    val simulatorResults by viewModel.simulatorResults.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val aiMessages by viewModel.aiMessages.collectAsState()
    val activeQuiz by viewModel.activeQuiz.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var subRouteStack by remember { mutableStateOf<List<SubRoute>>(emptyList()) }
    var showHomeExitDialog by remember { mutableStateOf(false) }

    val currentSubRoute = subRouteStack.lastOrNull()

    fun pushSubRoute(route: SubRoute) {
        subRouteStack = subRouteStack + route
    }

    fun popSubRoute() {
        if (subRouteStack.isNotEmpty()) {
            subRouteStack = subRouteStack.dropLast(1)
        }
    }

    // 1. Wait cleanly until DataStore emits loaded state so Onboarding never flashes on repeat launches
    if (!settings.isLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // 2. First-Launch Interactive Onboarding Tutorial (shown ONLY when onboardingCompleted == false)
    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            onFinishedOrSkipped = {
                viewModel.completeOnboarding()
            },
            onOnboardingActiveChanged = { active ->
                viewModel.adManager.isOnboardingActive = active
            }
        )
        return
    }

    // 3. Active Quiz / Examination Simulator Full-Screen Flow
    if (activeQuiz != null) {
        val quiz = activeQuiz!!
        ActiveQuizScreen(
            session = quiz,
            allSigns = allSigns,
            bookmarks = allBookmarks,
            bonusHintsCount = settings.bonusHintsCount,
            voiceState = voiceState,
            voiceEnabled = settings.voiceTtsEnabled,
            onSelectOption = { viewModel.selectQuizAnswer(it) },
            onNavigateQuestion = { viewModel.navigateQuizQuestion(it) },
            onToggleFlag = { viewModel.toggleFlagCurrentQuestion() },
            onUseHint = { viewModel.useHintOnCurrentQuestion() },
            onToggleBookmarkQuestion = { q ->
                viewModel.toggleBookmark(
                    itemType = "QUESTION",
                    itemId = q.id.toString(),
                    title = q.questionAr,
                    subtitle = q.optionsList().getOrElse(q.correctIndex) { "" }
                )
            },
            onSpeak = { viewModel.speakText(it) },
            onStopSpeak = { viewModel.stopSpeaking() },
            onSubmitQuiz = { viewModel.submitActiveQuiz() },
            onExitAndClose = {
                val wasCompleted = quiz.isCompleted
                viewModel.closeQuizSession()
                if (wasCompleted) {
                    viewModel.adManager.maybeShowInterstitialAtTransition(activity)
                }
            },
            onRetrySameMode = {
                val m = quiz.mode
                viewModel.startQuiz(mode = m, customTitleAr = quiz.titleAr)
            },
            onPracticeWrongAnswers = {
                viewModel.startQuiz(mode = QuizModeType.WRONG_PREV)
            }
        )
        return
    }

    // =========================================================================
    // 4. SYSTEM BACK HANDLING & POPSCOPE EXIT CONFIRMATION (Section 25)
    // =========================================================================
    // A. Sub-screen open -> Back pops to previous screen
    BackHandler(enabled = currentSubRoute != null) {
        viewModel.stopSpeaking()
        popSubRoute()
    }

    // B. Non-home bottom tab with no sub-screen -> Back returns to Home tab
    BackHandler(enabled = currentSubRoute == null && currentTab != MainNavTab.HOME) {
        currentTab = MainNavTab.HOME
    }

    // C. Main Home Screen PopScope Exit Confirmation:
    // Enabled ONLY when on MainNavTab.HOME with no sub-screen AND settings.exitConfirmationEnabled == true.
    // When settings.exitConfirmationEnabled == false, BackHandler is disabled so Android exits normally!
    BackHandler(
        enabled = currentSubRoute == null &&
            currentTab == MainNavTab.HOME &&
            settings.exitConfirmationEnabled
    ) {
        if (!showHomeExitDialog) {
            showHomeExitDialog = true
        }
    }

    if (showHomeExitDialog) {
        AlertDialog(
            onDismissRequest = { showHomeExitDialog = false },
            title = {
                Text(
                    text = "تأكيد الخروج",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text("هل تريد الخروج من التطبيق؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHomeExitDialog = false
                        activity?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DzCrimson)
                ) {
                    Text("خروج", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHomeExitDialog = false }) {
                    Text("إلغاء", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // =========================================================================
    // 5. SUB-ROUTE SCREENS OR 5-TAB MAIN SCAFFOLD
    // =========================================================================
    val activeSubRoute: SubRoute? = currentSubRoute
    if (activeSubRoute != null) {
        val route: SubRoute = activeSubRoute
        when (route) {
            is SubRoute.LessonDetail -> {
                val lesson = allLessons.firstOrNull { it.id == route.lessonId }
                if (lesson != null) {
                    LaunchedEffect(lesson.id) { viewModel.touchLesson(lesson.id) }
                    val isSaved = allBookmarks.any { it.itemKey == "LESSON:${lesson.id}" }
                    LessonDetailScreen(
                        lesson = lesson,
                        totalLessons = allLessons.size,
                        allSigns = allSigns,
                        isBookmarked = isSaved,
                        voiceState = voiceState,
                        voiceEnabled = settings.voiceTtsEnabled,
                        onBack = { popSubRoute() },
                        onToggleCompleted = { done ->
                            viewModel.toggleLessonCompleted(lesson.id, done)
                            if (done) {
                                viewModel.adManager.maybeShowInterstitialAtTransition(activity)
                            }
                        },
                        onToggleBookmark = {
                            viewModel.toggleBookmark("LESSON", lesson.id.toString(), lesson.titleAr, lesson.summary)
                        },
                        onSpeak = { viewModel.speakText(it) },
                        onStopSpeak = { viewModel.stopSpeaking() },
                        onReplaySpeak = { viewModel.replaySpeaking() },
                        onOpenSign = { sid -> pushSubRoute(SubRoute.SignDetail(sid)) },
                        onNavigateLesson = { targetId ->
                            subRouteStack = subRouteStack.dropLast(1) + SubRoute.LessonDetail(targetId)
                        },
                        onStartLessonQuiz = { lid ->
                            viewModel.startQuiz(
                                mode = QuizModeType.BY_LESSON,
                                lessonId = lid,
                                customTitleAr = "اختبار: ${lesson.titleAr}"
                            )
                        }
                    )
                } else {
                    popSubRoute()
                }
            }

            is SubRoute.SignDetail -> {
                val sign = allSigns.firstOrNull { it.id == route.signId }
                if (sign != null) {
                    LaunchedEffect(sign.id) { viewModel.markSignViewed(sign.id) }
                    val isSaved = allBookmarks.any { it.itemKey == "SIGN:${sign.id}" }
                    val relatedQuestions by androidx.compose.runtime.produceState(emptyList<com.autoquizdz.app.data.local.QuestionEntity>(), sign.id) {
                        value = viewModel.questionsForSign(sign.id)
                    }
                    TrafficSignDetailScreen(
                        sign = sign,
                        relatedQuestions = relatedQuestions,
                        allSigns = allSigns,
                        isBookmarked = isSaved,
                        voiceState = voiceState,
                        voiceEnabled = settings.voiceTtsEnabled,
                        onBack = { popSubRoute() },
                        onToggleBookmark = {
                            viewModel.toggleBookmark("SIGN", sign.id, "${sign.nameAr} (${sign.nameFr})", sign.meaning)
                        },
                        onSpeak = { viewModel.speakText(it) },
                        onStopSpeak = { viewModel.stopSpeaking() },
                        onOpenSign = { nextId ->
                            subRouteStack = subRouteStack.dropLast(1) + SubRoute.SignDetail(nextId)
                        },
                        onStartSignQuiz = {
                            viewModel.startQuiz(mode = QuizModeType.SIGNS_ONLY)
                        }
                    )
                } else {
                    popSubRoute()
                }
            }

            SubRoute.CarSimulator -> {
                CarPovSimulatorScreen(
                    pastResults = simulatorResults,
                    onSaveRun = { modeKey, scId, scTitle, score, maxScore, mistakes, passed, dur ->
                        viewModel.recordSimulatorResult(modeKey, scId, scTitle, score, maxScore, mistakes, passed, dur)
                    },
                    onSimulatorActiveChanged = { active ->
                        viewModel.adManager.isSimulatorActive = active
                    },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.RoadSituations -> {
                RoadSituationsScreen(
                    situations = allSituations,
                    bookmarks = allBookmarks,
                    onSolve = { id, sel, ok -> viewModel.solveRoadSituation(id, sel, ok) },
                    onToggleBookmark = { sit ->
                        viewModel.toggleBookmark("SITUATION", sit.id.toString(), sit.titleAr, sit.explanationAr)
                    },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.WrongAnswers -> {
                WrongAnswersScreen(
                    wrongQuestions = wrongQuestions,
                    onStartWrongQuiz = { viewModel.startQuiz(mode = QuizModeType.WRONG_PREV) },
                    onMarkMastered = { viewModel.markWrongQuestionMastered(it) },
                    onRemoveFromReview = { viewModel.removeQuestionFromWrongReview(it) },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.SmartRevision -> {
                SmartRevisionScreen(
                    categoryAccuracy = categoryAccuracy,
                    wrongCount = wrongQuestions.size,
                    totalAnswered = userAnswers.size,
                    totalBankQuestions = totalBankQuestions,
                    onStartSmartSession = {
                        viewModel.startQuiz(
                            mode = QuizModeType.UNTIMED,
                            categoryOverride = "SMART_REVISION",
                            customCount = 15,
                            customTitleAr = "جلسة المراجعة الذكية المخصصة"
                        )
                    },
                    onStartCategoryRevision = { catId, title ->
                        viewModel.startQuiz(
                            mode = QuizModeType.UNTIMED,
                            categoryOverride = catId,
                            customCount = 15,
                            customTitleAr = title
                        )
                    },
                    onStartHardRevision = {
                        viewModel.startQuiz(mode = QuizModeType.HARD_ONLY)
                    },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.Favorites -> {
                FavoritesScreen(
                    bookmarks = allBookmarks,
                    onOpenSign = { pushSubRoute(SubRoute.SignDetail(it)) },
                    onOpenLesson = { pushSubRoute(SubRoute.LessonDetail(it)) },
                    onOpenSituations = { pushSubRoute(SubRoute.RoadSituations) },
                    onRemoveBookmark = { bm ->
                        viewModel.toggleBookmark(bm.itemType, bm.itemId, bm.titlePreview, bm.subtitlePreview)
                    },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.UniversalSearch -> {
                UniversalSearchScreen(
                    results = searchResults,
                    history = searchHistory,
                    onQueryChange = { q, save -> viewModel.runUniversalSearch(q, save) },
                    onClearHistory = { viewModel.clearSearchHistory() },
                    onOpenSign = { pushSubRoute(SubRoute.SignDetail(it)) },
                    onOpenLesson = { pushSubRoute(SubRoute.LessonDetail(it)) },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.Dictionary -> {
                val guides = remember { viewModel.staticGuides() }
                BilingualDictionaryScreen(
                    terms = guides.terms,
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.LicenceGuide -> {
                val guides = remember { viewModel.staticGuides() }
                GuideChaptersScreen(
                    screenTitle = "دليل رخصة السياقة الجزائرية",
                    chapters = guides.licenceGuide,
                    canRequestAds = viewModel.adManager.canRequestAds,
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.ViolationsGuide -> {
                val guides = remember { viewModel.staticGuides() }
                GuideChaptersScreen(
                    screenTitle = "المخالفات والجنح المرورية",
                    chapters = guides.violationsGuide,
                    canRequestAds = viewModel.adManager.canRequestAds,
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.AiTeacher -> {
                AiDrivingTeacherScreen(
                    messages = aiMessages,
                    onSendQuestion = { viewModel.sendAiTeacherQuestion(it) },
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.Achievements -> {
                AchievementsScreen(
                    achievements = achievements,
                    xpPoints = settings.xpPoints,
                    levelTitle = settings.levelInfo.titleAr,
                    levelProgress = settings.levelInfo.progressInLevel,
                    streakDays = settings.dailyStreak,
                    onBack = { popSubRoute() }
                )
            }

            SubRoute.Settings -> {
                SettingsScreen(
                    settings = settings,
                    onSelectTheme = { viewModel.setThemeMode(it) },
                    onToggleExitConfirm = { viewModel.setExitConfirmationEnabled(it) },
                    onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
                    onToggleSound = { viewModel.setSoundEffectsEnabled(it) },
                    onToggleVoiceTts = { viewModel.setVoiceTtsEnabled(it) },
                    onToggleFrenchTerms = { viewModel.setShowFrenchTerms(it) },
                    onSelectFontScale = { viewModel.setFontScaleMode(it) },
                    onResetProgress = { viewModel.resetAllProgress() },
                    onBack = { popSubRoute() }
                )
            }
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                MainNavTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.labelAr) },
                        label = {
                            Text(
                                text = tab.labelAr,
                                fontWeight = if (currentTab == tab) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        if (!isDbReady && allLessons.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Crossfade(
                targetState = currentTab,
                modifier = Modifier.padding(innerPadding),
                label = "mainTabCrossfade"
            ) { tab ->
                when (tab) {
                    MainNavTab.HOME -> {
                        HomeDashboardScreen(
                            settings = settings,
                            totalBankQuestions = totalBankQuestions,
                            userAnswers = userAnswers,
                            wrongCount = wrongQuestions.size,
                            bookmarksCount = allBookmarks.size,
                            lessons = allLessons,
                            recentLessons = recentLessons,
                            quizResults = quizResults,
                            achievements = achievements,
                            todayChallenge = todayChallenge,
                            canRequestAds = viewModel.adManager.canRequestAds,
                            onOpenExamSim = {
                                viewModel.startQuiz(
                                    mode = QuizModeType.FINAL_EXAM_SIM,
                                    customCount = 30,
                                    customTimerSeconds = 1500,
                                    customTitleAr = "امتحان تجريبي (30 سؤالاً)"
                                )
                            },
                            onOpenQuickQuiz = { viewModel.startQuiz(mode = QuizModeType.QUICK_10) },
                            onOpenLearning = { currentTab = MainNavTab.LEARNING },
                            onOpenLessonDetail = { pushSubRoute(SubRoute.LessonDetail(it)) },
                            onOpenSigns = { currentTab = MainNavTab.SIGNS },
                            onOpenWrongAnswers = { pushSubRoute(SubRoute.WrongAnswers) },
                            onOpenFavorites = { pushSubRoute(SubRoute.Favorites) },
                            onOpenSmartRevision = { pushSubRoute(SubRoute.SmartRevision) },
                            onOpenDailyChallenge = { viewModel.startQuiz(mode = QuizModeType.DAILY_CHALLENGE) },
                            onOpenAchievements = { pushSubRoute(SubRoute.Achievements) },
                            onOpenSimulator = { pushSubRoute(SubRoute.CarSimulator) },
                            onOpenRoadSituations = { pushSubRoute(SubRoute.RoadSituations) },
                            onOpenLicenceGuide = { pushSubRoute(SubRoute.LicenceGuide) },
                            onOpenViolations = { pushSubRoute(SubRoute.ViolationsGuide) },
                            onOpenDictionary = { pushSubRoute(SubRoute.Dictionary) },
                            onOpenAiTeacher = { pushSubRoute(SubRoute.AiTeacher) },
                            onOpenSearch = { pushSubRoute(SubRoute.UniversalSearch) },
                            onOpenSettings = { pushSubRoute(SubRoute.Settings) },
                            onOpenProfile = { currentTab = MainNavTab.PROFILE },
                        )
                    }

                    MainNavTab.LEARNING -> {
                        LearningCenterScreen(
                            lessons = allLessons,
                            bookmarks = allBookmarks,
                            canRequestAds = viewModel.adManager.canRequestAds,
                            onOpenLesson = { pushSubRoute(SubRoute.LessonDetail(it)) },
                            onOpenRoadSituations = { pushSubRoute(SubRoute.RoadSituations) },
                            onOpenDictionary = { pushSubRoute(SubRoute.Dictionary) },
                            onOpenAiTeacher = { pushSubRoute(SubRoute.AiTeacher) },
                        )
                    }

                    MainNavTab.SIGNS -> {
                        TrafficSignsLibraryScreen(
                            signs = allSigns,
                            recentSigns = recentSigns,
                            bookmarks = allBookmarks,
                            showFrenchTerms = settings.showFrenchTerms,
                            canRequestAds = viewModel.adManager.canRequestAds,
                            onSelectSign = { pushSubRoute(SubRoute.SignDetail(it.id)) },
                            onStartSignsQuiz = { viewModel.startQuiz(mode = QuizModeType.SIGNS_ONLY) },
                        )
                    }

                    MainNavTab.EXAMS -> {
                        ExamsHubScreen(
                            lessons = allLessons,
                            wrongQuestionsCount = wrongQuestions.size,
                            bonusHintsCount = settings.bonusHintsCount,
                            todayChallenge = todayChallenge,
                            recentResults = quizResults,
                            onStartMode = { mode, lessonId, diff, customCount, customSec, title ->
                                viewModel.startQuiz(
                                    mode = mode,
                                    lessonId = lessonId,
                                    difficulty = diff,
                                    customCount = customCount,
                                    customTimerSeconds = customSec,
                                    customTitleAr = title,
                                )
                            },
                            onWatchRewardedAd = {
                                viewModel.adManager.showVoluntaryRewardedAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        viewModel.grantVoluntaryRewardBonus()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("تم منح المكافأة: +3 تلميحات إضافية و+40 XP!")
                                        }
                                    },
                                    onUnavailable = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("الإعلان المكافئ غير متاح حالياً (وضع عدم الاتصال). كافة الاختبارات مفتوحة لك مجاناً!")
                                        }
                                    }
                                )
                            },
                            onOpenWrongAnswersReview = { pushSubRoute(SubRoute.WrongAnswers) },
                            onOpenSmartRevision = { pushSubRoute(SubRoute.SmartRevision) },
                        )
                    }

                    MainNavTab.PROFILE -> {
                        ProfileAndStatsScreen(
                            settings = settings,
                            userAnswers = userAnswers,
                            lessons = allLessons,
                            quizResults = quizResults,
                            simulatorResults = simulatorResults,
                            achievements = achievements,
                            categoryAccuracy = categoryAccuracy,
                            onUpdateProfile = { name, av, goal -> viewModel.updateProfile(name, av, goal) },
                            onOpenSettings = { pushSubRoute(SubRoute.Settings) },
                            onOpenAchievements = { pushSubRoute(SubRoute.Achievements) },
                            onResetProgress = { viewModel.resetAllProgress() },
                        )
                    }
                }
            }
        }
    }
}
