package com.autoquizdz.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.autoquizdz.app.AutoQuizApplication
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.preferences.FontScaleMode
import com.autoquizdz.app.data.preferences.ThemeMode
import com.autoquizdz.app.data.preferences.UserPreferencesRepository
import com.autoquizdz.app.data.preferences.UserSettingsAndProfile
import com.autoquizdz.app.data.repository.AiTeacherReply
import com.autoquizdz.app.data.repository.AutoQuizRepository
import com.autoquizdz.app.data.repository.QuizModeType
import com.autoquizdz.app.notifications.ReminderScheduler
import com.autoquizdz.app.voice.VoicePlaybackState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ActiveQuizSession(
    val mode: QuizModeType,
    val titleAr: String,
    val isPracticeImmediateFeedback: Boolean,
    val questions: List<QuestionEntity>,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val flaggedQuestionIds: Set<Int> = emptySet(),
    val eliminatedOptionForQuestion: Map<Int, Int> = emptyMap(),
    val totalTimeSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val isCompleted: Boolean = false,
    val finishedResult: QuizResultEntity? = null,
) {
    val currentQuestion: QuestionEntity?
        get() = questions.getOrNull(currentIndex)
}

data class UniversalSearchResults(
    val query: String = "",
    val signs: List<TrafficSignEntity> = emptyList(),
    val lessons: List<LessonEntity> = emptyList(),
    val questions: List<QuestionEntity> = emptyList(),
    val terms: List<DictionaryTerm> = emptyList(),
)

data class AiChatMessage(
    val isUser: Boolean,
    val text: String,
    val legalNote: String = "",
    val adviceNote: String = "",
)

class AutoQuizViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AutoQuizApplication
    val repository: AutoQuizRepository = app.repository
    val adManager = app.adManager
    val voiceController = app.voiceController

    private val _isDatabaseReady = MutableStateFlow(false)
    val isDatabaseReady: StateFlow<Boolean> = _isDatabaseReady.asStateFlow()

    val settingsState: StateFlow<UserSettingsAndProfile> = repository.prefs.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSettingsAndProfile(isLoaded = false),
        )

    val voiceState: StateFlow<VoicePlaybackState> = voiceController.state

    val totalQuestionsInBank: StateFlow<Int> = repository.dao.observeQuestionsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1004)

    val allSigns: StateFlow<List<TrafficSignEntity>> = repository.dao.observeAllSigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSigns: StateFlow<List<TrafficSignEntity>> = repository.dao.observeRecentlyViewedSigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLessons: StateFlow<List<LessonEntity>> = repository.dao.observeAllLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentLessons: StateFlow<List<LessonEntity>> = repository.dao.observeRecentLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSituations: StateFlow<List<RoadSituationEntity>> = repository.dao.observeAllSituations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUserAnswers: StateFlow<List<UserAnswerEntity>> = repository.dao.observeAllUserAnswers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wrongQuestions: StateFlow<List<WrongQuestionTuple>> = repository.dao.observeWrongQuestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryAccuracy: StateFlow<List<CategoryAccuracyTuple>> = repository.dao.observeCategoryAccuracy()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizResults: StateFlow<List<QuizResultEntity>> = repository.dao.observeQuizResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.dao.observeAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = repository.dao.observeAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayChallenge: StateFlow<DailyChallengeEntity?> = repository.dao
        .observeDailyChallenge(UserPreferencesRepository.todayKey())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val simulatorResults: StateFlow<List<SimulatorResultEntity>> = repository.dao.observeSimulatorResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.dao.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeQuiz = MutableStateFlow<ActiveQuizSession?>(null)
    val activeQuiz: StateFlow<ActiveQuizSession?> = _activeQuiz.asStateFlow()
    private var quizTimerJob: Job? = null

    private val _searchResults = MutableStateFlow(UniversalSearchResults())
    val searchResults: StateFlow<UniversalSearchResults> = _searchResults.asStateFlow()

    private val _aiMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                isUser = false,
                text = "مرحباً بك! أنا المعلم الذكي لقانون المرور الجزائري (أعمل محلياً بدون إنترنت). اسألني عن أي قاعدة مثل: الأولوية في الدوار، السرعة في المطر، الرخصة الاختبارية 80، الفرق بين التوقف والوقوف، أو أي إشارة مرور!",
                legalNote = "جميع الإجابات مستندة حصراً إلى القواعد الموثقة دون تأليف نصوص قانونية.",
            )
        )
    )
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
            _isDatabaseReady.value = true
        }
    }

    fun staticGuides() = repository.getStaticGuides()

    // --- Onboarding & Settings ---
    fun completeOnboarding() {
        adManager.isOnboardingActive = false
        viewModelScope.launch {
            repository.prefs.completeOnboarding()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.prefs.setThemeMode(mode) }
    }

    fun setExitConfirmationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setExitConfirmationEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setNotificationsEnabled(enabled)
            ReminderScheduler.syncSchedule(app, enabled)
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setSoundEffectsEnabled(enabled) }
    }

    fun setVoiceTtsEnabled(enabled: Boolean) {
        if (!enabled) voiceController.stop()
        viewModelScope.launch { repository.prefs.setVoiceTtsEnabled(enabled) }
    }

    fun setShowFrenchTerms(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setShowFrenchTerms(enabled) }
    }

    fun setFontScaleMode(mode: FontScaleMode) {
        viewModelScope.launch { repository.prefs.setFontScaleMode(mode) }
    }

    fun updateProfile(username: String, avatarIndex: Int, dailyGoal: Int) {
        viewModelScope.launch { repository.prefs.updateProfile(username, avatarIndex, dailyGoal) }
    }

    fun resetAllProgress() {
        viewModelScope.launch { repository.resetAllUserProgress() }
    }

    // --- Voice Learning ---
    fun speakText(text: String) {
        voiceController.speak(text, settingsState.value.voiceTtsEnabled)
    }

    fun stopSpeaking() {
        voiceController.stop()
    }

    fun replaySpeaking() {
        voiceController.replay(settingsState.value.voiceTtsEnabled)
    }

    // --- Signs, Lessons, Situations & Bookmarks ---
    fun markSignViewed(signId: String) {
        viewModelScope.launch {
            repository.dao.markSignViewed(signId, System.currentTimeMillis())
        }
    }

    fun touchLesson(lessonId: Int) {
        viewModelScope.launch {
            repository.dao.touchLessonStudied(lessonId, System.currentTimeMillis())
        }
    }

    fun toggleLessonCompleted(lessonId: Int, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleLessonCompleted(lessonId, completed)
        }
    }

    /** Exam questions linked to a traffic sign (shown on the sign detail page). */
    suspend fun questionsForSign(signId: String): List<com.autoquizdz.app.data.local.QuestionEntity> =
        repository.dao.getQuestionsBySign(signId)

    fun solveRoadSituation(id: Int, selectedIndex: Int, isCorrect: Boolean) {
        viewModelScope.launch {
            repository.dao.markSituationSolved(id, selectedIndex)
            if (isCorrect) {
                repository.prefs.addXpAndRecordActivity(15)
            }
        }
    }

    fun toggleBookmark(itemType: String, itemId: String, title: String, subtitle: String) {
        viewModelScope.launch {
            repository.toggleBookmark(itemType, itemId, title, subtitle)
        }
    }

    fun markWrongQuestionMastered(questionId: Int) {
        viewModelScope.launch { repository.dao.markQuestionMastered(questionId) }
    }

    fun removeQuestionFromWrongReview(questionId: Int) {
        viewModelScope.launch { repository.dao.removeFromWrongReview(questionId) }
    }

    // --- Quiz & Examination Engine ---
    fun startQuiz(
        mode: QuizModeType,
        lessonId: Int = -1,
        difficulty: String = "",
        categoryOverride: String = "",
        customCount: Int = -1,
        customTimerSeconds: Int = -1,
        customTitleAr: String = "",
    ) {
        quizTimerJob?.cancel()
        voiceController.stop()
        viewModelScope.launch {
            val qs = if (categoryOverride == "SMART_REVISION") {
                repository.buildSmartRevisionSession(if (customCount > 0) customCount else 15)
            } else {
                repository.buildQuizQuestions(
                    mode = mode,
                    lessonId = lessonId,
                    difficulty = difficulty,
                    categoryOverride = categoryOverride,
                    customCount = customCount,
                )
            }
            if (qs.isEmpty()) return@launch

            val timerSec = if (customTimerSeconds >= 0) customTimerSeconds else mode.timedSeconds
            val immediateFeedback = !mode.isOfficialSim
            adManager.isExamOrQuizActive = true
            _activeQuiz.value = ActiveQuizSession(
                mode = mode,
                titleAr = customTitleAr.ifBlank { mode.titleAr },
                isPracticeImmediateFeedback = immediateFeedback,
                questions = qs,
                totalTimeSeconds = timerSec,
                remainingSeconds = timerSec,
            )

            quizTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val cur = _activeQuiz.value ?: break
                    if (cur.isCompleted) break
                    val nextElapsed = cur.elapsedSeconds + 1
                    if (cur.totalTimeSeconds > 0) {
                        val nextRem = (cur.remainingSeconds - 1).coerceAtLeast(0)
                        _activeQuiz.value = cur.copy(
                            elapsedSeconds = nextElapsed,
                            remainingSeconds = nextRem,
                        )
                        if (nextRem == 0) {
                            submitActiveQuiz()
                            break
                        }
                    } else {
                        _activeQuiz.value = cur.copy(elapsedSeconds = nextElapsed)
                    }
                }
            }
        }
    }

    fun selectQuizAnswer(optionIndex: Int) {
        val cur = _activeQuiz.value ?: return
        if (cur.isCompleted) return
        val q = cur.currentQuestion ?: return
        // In practice mode, lock option once chosen so immediate correction is authentic; in official exam sim allow changing before submit
        if (cur.isPracticeImmediateFeedback && cur.selectedAnswers.containsKey(q.id)) return
        _activeQuiz.value = cur.copy(
            selectedAnswers = cur.selectedAnswers + (q.id to optionIndex)
        )
    }

    fun navigateQuizQuestion(targetIndex: Int) {
        val cur = _activeQuiz.value ?: return
        voiceController.stop()
        if (targetIndex in cur.questions.indices) {
            _activeQuiz.value = cur.copy(currentIndex = targetIndex)
        }
    }

    fun toggleFlagCurrentQuestion() {
        val cur = _activeQuiz.value ?: return
        val q = cur.currentQuestion ?: return
        val nextFlags = if (q.id in cur.flaggedQuestionIds) {
            cur.flaggedQuestionIds - q.id
        } else {
            cur.flaggedQuestionIds + q.id
        }
        _activeQuiz.value = cur.copy(flaggedQuestionIds = nextFlags)
    }

    fun useHintOnCurrentQuestion() {
        val cur = _activeQuiz.value ?: return
        val q = cur.currentQuestion ?: return
        if (cur.eliminatedOptionForQuestion.containsKey(q.id)) return
        viewModelScope.launch {
            if (repository.prefs.consumeHintIfAvailable()) {
                val wrongIndices = q.optionsList().indices.filter { it != q.correctIndex }
                val pickToEliminate = wrongIndices.randomOrNull() ?: return@launch
                val latest = _activeQuiz.value ?: return@launch
                _activeQuiz.value = latest.copy(
                    eliminatedOptionForQuestion = latest.eliminatedOptionForQuestion + (q.id to pickToEliminate)
                )
            }
        }
    }

    fun submitActiveQuiz() {
        val cur = _activeQuiz.value ?: return
        if (cur.isCompleted) return
        quizTimerJob?.cancel()
        voiceController.stop()
        adManager.isExamOrQuizActive = false
        viewModelScope.launch {
            val saved = repository.completeQuizSession(
                mode = cur.mode,
                questions = cur.questions,
                selectedAnswers = cur.selectedAnswers,
                durationSeconds = cur.elapsedSeconds.coerceAtLeast(1),
            )
            _activeQuiz.value = cur.copy(
                isCompleted = true,
                finishedResult = saved,
            )
        }
    }

    fun closeQuizSession() {
        quizTimerJob?.cancel()
        voiceController.stop()
        adManager.isExamOrQuizActive = false
        _activeQuiz.value = null
    }

    fun grantVoluntaryRewardBonus() {
        viewModelScope.launch {
            repository.prefs.grantRewardedBonus(extraHints = 3, extraXp = 40)
        }
    }

    // --- Simulator Persistence ---
    fun recordSimulatorResult(
        modeKey: String,
        scenarioId: Int,
        scenarioTitleAr: String,
        score: Int,
        maxScore: Int,
        mistakesCount: Int,
        rulesPassed: Int,
        durationSeconds: Int,
    ) {
        viewModelScope.launch {
            repository.recordSimulatorRun(
                modeKey = modeKey,
                scenarioId = scenarioId,
                scenarioTitleAr = scenarioTitleAr,
                score = score,
                maxScore = maxScore,
                mistakesCount = mistakesCount,
                rulesPassed = rulesPassed,
                durationSeconds = durationSeconds,
            )
        }
    }

    // --- Universal Search ---
    fun runUniversalSearch(query: String, persistHistory: Boolean = false) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _searchResults.value = UniversalSearchResults()
            return
        }
        viewModelScope.launch {
            if (persistHistory) {
                repository.saveSearchQuery(trimmed)
            }
            val signs = repository.dao.searchSigns(trimmed)
            val lessons = repository.dao.searchLessons(trimmed)
            val questions = repository.dao.searchQuestions(trimmed)
            val terms = staticGuides().terms.filter {
                it.termAr.contains(trimmed, ignoreCase = true) ||
                    it.termFr.contains(trimmed, ignoreCase = true) ||
                    it.definitionAr.contains(trimmed, ignoreCase = true)
            }
            _searchResults.value = UniversalSearchResults(
                query = trimmed,
                signs = signs,
                lessons = lessons,
                questions = questions,
                terms = terms,
            )
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.dao.clearSearchHistory() }
    }

    // --- Offline AI Driving Teacher ---
    fun sendAiTeacherQuestion(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        _aiMessages.value = _aiMessages.value + AiChatMessage(isUser = true, text = clean)
        viewModelScope.launch {
            val reply: AiTeacherReply = repository.askAiDrivingTeacher(clean)
            _aiMessages.value = _aiMessages.value + AiChatMessage(
                isUser = false,
                text = reply.matchedTopicTitle,
                legalNote = reply.legalRuleText,
                adviceNote = "${reply.practicalAdviceText}\n\n${reply.verificationNote}",
            )
        }
    }
}
