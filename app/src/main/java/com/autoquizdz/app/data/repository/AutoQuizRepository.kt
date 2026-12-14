package com.autoquizdz.app.data.repository

import android.content.Context
import com.autoquizdz.app.data.local.*
import com.autoquizdz.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.random.Random

enum class QuizModeType(
    val key: String,
    val titleAr: String,
    val subtitleAr: String,
    val defaultCount: Int,
    val timedSeconds: Int,
    val isOfficialSim: Boolean = false,
) {
    QUICK_10("quick_10", "اختبار سريع", "10 أسئلة عشوائية للمراجعة السريعة", 10, 420),
    SHORT_20("short_20", "اختبار قصير", "20 سؤالاً متنوعاً من جميع المحاور", 20, 900),
    FULL_40("full_40", "اختبار شامل", "40 سؤالاً تغطي كافة قواعد قانون المرور", 40, 1800),
    RANDOM("random", "اختبار عشوائي", "تشكيلة متجددة من بنك الأسئلة (25 سؤالاً)", 25, 1100),
    SIGNS_ONLY("signs_only", "اختبار إشارات المرور", "الخطر، المنع، الإجبار، الإرشاد والأولوية", 20, 800),
    PRIORITY_ONLY("priority_only", "اختبار الأولوية", "حق المرور، إشارة قف، أترك المرور والأعوان", 20, 900),
    INTERSECTIONS("intersections", "اختبار التقاطعات", "الملتقيات المتكافئة، الدوارات والأضواء", 20, 900),
    MECHANICS("mechanics", "اختبار الميكانيك", "المحرك، الإطارات، الفرامل ولوحة القيادة", 15, 700),
    SAFETY("safety", "اختبار السلامة المرورية", "مسافة الأمان، حزام الأمان، الإسعاف والوقاية", 20, 850),
    HARD_ONLY("hard_only", "اختبار الأسئلة الصعبة", "وضعيات متقدمة ودقيقة للمتمكنين", 20, 1000),
    WRONG_PREV("wrong_prev", "اختبار الأخطاء السابقة", "تصفية الأسئلة التي أخطأت فيها سابقاً", 15, 0),
    DAILY_CHALLENGE("daily_challenge", "التحدي اليومي", "10 أسئلة يومية متجددة مع مكافأة XP", 10, 480),
    BY_LESSON("by_lesson", "اختبار حسب الدروس", "أسئلة مرتبطة بدرس محدد تختاره", 12, 0),
    BY_DIFFICULTY("by_difficulty", "اختبار حسب مستوى الصعوبة", "سهل، متوسط، أو صعب حسب اختيارك", 15, 720),
    UNTIMED("untimed", "اختبار بدون توقيت", "تدريب هادئ مع تصحيح وشرح فوري وصوتي", 20, 0),
    FINAL_EXAM_SIM("final_exam_sim", "اختبار المحاكاة النهائية", "محاكاة تدريبية شاملة بواجهة امتحان رسمية", 30, 1500, isOfficialSim = true);

    companion object {
        fun fromKey(key: String): QuizModeType =
            entries.firstOrNull { it.key == key } ?: QUICK_10
    }
}

object CategoryCatalog {
    val questionCategoryNamesAr: Map<String, String> = mapOf(
        "traffic_signs" to "إشارات المرور",
        "priority" to "الأولوية وحق المرور",
        "intersections" to "التقاطعات والملتقيات",
        "speed_limits" to "السرعة القانونية",
        "overtaking" to "التجاوز والتقابل",
        "parking" to "الوقوف والتوقف",
        "road_markings" to "علامات الطريق الأرضية",
        "safety" to "السلامة المرورية",
        "mechanics" to "ميكانيك السيارات",
        "first_aid" to "الإسعافات الأولية",
        "regulations" to "قواعد وتنظيمات المرور",
        "driving_situations" to "وضعيات السياقة",
        "highway" to "السير في الطرق السريعة",
        "lighting" to "الأضواء واستعمالها",
        "weather" to "القيادة في الظروف الصعبة",
    )

    val signCategoryNamesAr: List<Pair<String, String>> = listOf(
        "all" to "الكل",
        "danger" to "إشارات الخطر",
        "prohibition" to "إشارات المنع",
        "mandatory" to "إشارات الإجبار",
        "end_prohibition" to "إشارات نهاية المنع",
        "guidance" to "إشارات الإرشاد",
        "priority" to "إشارات الأولوية",
        "parking" to "إشارات التوقف والوقوف",
        "roadworks" to "إشارات الأشغال",
        "temporary" to "الإشارات المؤقتة",
        "police" to "إشارات أعوان المرور",
        "markings" to "العلامات الأرضية",
        "lights" to "إشارات المرور الضوئية",
    )

    fun questionCategoryAr(id: String): String = questionCategoryNamesAr[id] ?: id
    fun signCategoryAr(id: String): String = signCategoryNamesAr.firstOrNull { it.first == id }?.second ?: id
}

data class AiTeacherReply(
    val matchedTopicTitle: String,
    val legalRuleText: String,
    val practicalAdviceText: String,
    val verificationNote: String,
)

class AutoQuizRepository(
    private val appContext: Context,
    val dao: AppDao,
    val prefs: UserPreferencesRepository,
) {
    suspend fun initializeDatabase() {
        AssetDatabaseSeeder.ensureSeeded(appContext, dao)
    }

    fun getStaticGuides(): AssetDatabaseSeeder.StaticGuidesBundle =
        AssetDatabaseSeeder.loadStaticGuides(appContext)

    // --- Quiz Question Builder supporting all 16 quiz modes + Smart Revision ---
    suspend fun buildQuizQuestions(
        mode: QuizModeType,
        lessonId: Int = -1,
        difficulty: String = "",
        categoryOverride: String = "",
        customCount: Int = -1,
        todayDateKey: String = UserPreferencesRepository.todayKey(),
    ): List<QuestionEntity> = withContext(Dispatchers.IO) {
        val count = if (customCount > 0) customCount else mode.defaultCount
        val pool: List<QuestionEntity> = when {
            categoryOverride.isNotBlank() -> dao.getQuestionsByCategory(categoryOverride)
            mode == QuizModeType.SIGNS_ONLY -> dao.getQuestionsByCategory("traffic_signs")
            mode == QuizModeType.PRIORITY_ONLY -> dao.getQuestionsByCategory("priority")
            mode == QuizModeType.INTERSECTIONS -> dao.getQuestionsByCategory("intersections")
            mode == QuizModeType.MECHANICS -> dao.getQuestionsByCategory("mechanics")
            mode == QuizModeType.SAFETY -> {
                dao.getQuestionsByCategory("safety") + dao.getQuestionsByCategory("first_aid")
            }
            mode == QuizModeType.HARD_ONLY -> dao.getQuestionsByDifficulty("صعب")
            mode == QuizModeType.WRONG_PREV -> {
                val wrongs = dao.getWrongQuestionsForQuiz()
                wrongs.ifEmpty { dao.getUnansweredQuestions(count).ifEmpty { dao.getAllQuestions() } }
            }
            mode == QuizModeType.BY_LESSON && lessonId > 0 -> {
                val byLesson = dao.getQuestionsByLesson(lessonId)
                byLesson.ifEmpty { dao.getAllQuestions() }
            }
            mode == QuizModeType.BY_DIFFICULTY && difficulty.isNotBlank() -> {
                dao.getQuestionsByDifficulty(difficulty).ifEmpty { dao.getAllQuestions() }
            }
            mode == QuizModeType.DAILY_CHALLENGE -> {
                val all = dao.getAllQuestions()
                if (all.isEmpty()) emptyList() else {
                    val seed = todayDateKey.hashCode().toLong()
                    all.shuffled(Random(seed)).distinctBy { it.id }.take(10)
                }
            }
            mode == QuizModeType.FINAL_EXAM_SIM || mode == QuizModeType.FULL_40 -> {
                // Balanced multi-category selection across Signs, Priority/Intersections, and Rules/Safety
                val all = dao.getAllQuestions().shuffled()
                val signsPart = all.filter { it.category == "traffic_signs" || it.category == "road_markings" }.take(count / 3)
                val prioPart = all.filter { it.category == "priority" || it.category == "intersections" }.take(count / 3)
                val pickedIds = (signsPart + prioPart).map { it.id }.toSet()
                val restPart = all.filter { it.id !in pickedIds }.take(count - pickedIds.size)
                (signsPart + prioPart + restPart).shuffled()
            }
            else -> dao.getAllQuestions()
        }

        if (mode == QuizModeType.DAILY_CHALLENGE) {
            pool
        } else {
            pool.shuffled().take(count)
        }
    }

    suspend fun buildSmartRevisionSession(maxCount: Int = 15): List<QuestionEntity> = withContext(Dispatchers.IO) {
        val wrongs = dao.getWrongQuestionsForQuiz()
        val unanswered = dao.getUnansweredQuestions(maxCount)
        val hard = dao.getQuestionsByDifficulty("صعب").shuffled()
        val combined = LinkedHashMap<Int, QuestionEntity>()
        wrongs.take(8).forEach { combined[it.id] = it }
        unanswered.shuffled().take(5).forEach { combined.putIfAbsent(it.id, it) }
        hard.forEach {
            if (combined.size < maxCount) combined.putIfAbsent(it.id, it)
        }
        combined.values.toList()
    }

    // --- Record single question answer & update wrong-answers review ---
    suspend fun recordQuestionAnswer(questionId: Int, selectedOption: Int, isCorrect: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getUserAnswer(questionId)
        val now = System.currentTimeMillis()
        val updated = if (existing == null) {
            UserAnswerEntity(
                questionId = questionId,
                selectedOption = selectedOption,
                isCorrect = isCorrect,
                attemptsCount = 1,
                wrongCount = if (isCorrect) 0 else 1,
                mastered = isCorrect,
                inWrongReview = !isCorrect,
                lastAnsweredAt = now,
            )
        } else {
            val newWrongCount = existing.wrongCount + if (isCorrect) 0 else 1
            // Keep in wrong review if newly wrong; if previously in wrong review and answered right twice or marked, allow user control
            val keepInWrong = if (!isCorrect) true else existing.inWrongReview && !existing.mastered
            existing.copy(
                selectedOption = selectedOption,
                isCorrect = isCorrect,
                attemptsCount = existing.attemptsCount + 1,
                wrongCount = newWrongCount,
                inWrongReview = keepInWrong,
                lastAnsweredAt = now,
            )
        }
        dao.upsertUserAnswer(updated)
    }

    // --- Finish Quiz / Exam, calculate XP, Daily Challenge single-reward guard & Achievements ---
    suspend fun completeQuizSession(
        mode: QuizModeType,
        questions: List<QuestionEntity>,
        selectedAnswers: Map<Int, Int>,
        durationSeconds: Int,
        todayDateKey: String = UserPreferencesRepository.todayKey(),
    ): QuizResultEntity = withContext(Dispatchers.IO) {
        var correct = 0
        var wrong = 0
        var unanswered = 0
        val catTotals = mutableMapOf<String, Pair<Int, Int>>() // cat -> (correct, total)

        for (q in questions) {
            val sel = selectedAnswers[q.id]
            val prev = catTotals[q.category] ?: (0 to 0)
            if (sel == null || sel < 0) {
                unanswered++
                catTotals[q.category] = prev.first to (prev.second + 1)
            } else {
                val ok = sel == q.correctIndex
                if (ok) correct++ else wrong++
                catTotals[q.category] = (prev.first + if (ok) 1 else 0) to (prev.second + 1)
                recordQuestionAnswer(q.id, sel, ok)
            }
        }

        val total = questions.size.coerceAtLeast(1)
        val pct = ((correct * 100f) / total.toFloat()).toInt().coerceIn(0, 100)
        val breakdownJson = JSONObject().apply {
            catTotals.forEach { (cat, pair) ->
                put(cat, "${pair.first}/${pair.second}")
            }
        }.toString()

        val now = System.currentTimeMillis()
        val entity = QuizResultEntity(
            modeKey = mode.key,
            modeTitleAr = mode.titleAr,
            isOfficialSim = mode.isOfficialSim,
            totalQuestions = questions.size,
            correctCount = correct,
            wrongCount = wrong,
            unansweredCount = unanswered,
            scorePercent = pct,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            categoryBreakdownJson = breakdownJson,
            completedAt = now,
        )
        val newId = dao.insertQuizResult(entity)

        // XP Award & Daily Challenge anti-duplicate reward guard
        var xpEarned = correct * 8 + if (pct >= 80) 25 else 5
        if (mode == QuizModeType.DAILY_CHALLENGE) {
            val existingDaily = dao.getDailyChallenge(todayDateKey)
            if (existingDaily != null && existingDaily.isClaimed) {
                // Prevent claiming the same daily challenge reward multiple times on the same date!
                xpEarned = 0
                dao.upsertDailyChallenge(
                    existingDaily.copy(
                        completedCount = questions.size,
                        scorePercent = maxOf(existingDaily.scorePercent, pct),
                        completedAt = now,
                    )
                )
            } else {
                val dailyBonus = 60 + (correct * 5)
                xpEarned = dailyBonus
                dao.upsertDailyChallenge(
                    DailyChallengeEntity(
                        dateKey = todayDateKey,
                        challengeType = "DAILY_10",
                        titleAr = "تحدي اليوم (10 أسئلة متنوعة)",
                        targetCount = questions.size,
                        completedCount = questions.size,
                        scorePercent = pct,
                        xpAwarded = dailyBonus,
                        isClaimed = true,
                        completedAt = now,
                    )
                )
            }
        }

        val newStreak = prefs.addXpAndRecordActivity(xpEarned, todayDateKey)
        evaluateAndUnlockAchievements(
            latestScorePct = pct,
            latestTotalQ = questions.size,
            isOfficialSim = mode.isOfficialSim,
            currentStreak = newStreak,
            todayDateKey = todayDateKey,
        )

        entity.copy(id = newId)
    }

    suspend fun toggleLessonCompleted(lessonId: Int, completed: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.setLessonCompleted(lessonId, completed, now)
        if (completed) {
            val streak = prefs.addXpAndRecordActivity(35)
            evaluateAndUnlockAchievements(0, 0, false, streak)
        }
    }

    suspend fun recordSimulatorRun(
        modeKey: String,
        scenarioId: Int,
        scenarioTitleAr: String,
        score: Int,
        maxScore: Int,
        mistakesCount: Int,
        rulesPassed: Int,
        durationSeconds: Int,
    ) = withContext(Dispatchers.IO) {
        dao.insertSimulatorResult(
            SimulatorResultEntity(
                modeKey = modeKey,
                scenarioId = scenarioId,
                scenarioTitleAr = scenarioTitleAr,
                score = score,
                maxScore = maxScore,
                mistakesCount = mistakesCount,
                rulesPassed = rulesPassed,
                durationSeconds = durationSeconds,
                completedAt = System.currentTimeMillis(),
            )
        )
        val xp = (rulesPassed * 12).coerceAtLeast(15)
        val streak = prefs.addXpAndRecordActivity(xp)
        evaluateAndUnlockAchievements(0, 0, false, streak)
    }

    suspend fun toggleBookmark(
        itemType: String,
        itemId: String,
        titlePreview: String,
        subtitlePreview: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val key = "$itemType:$itemId"
        val existing = dao.getBookmark(key)
        if (existing != null) {
            dao.deleteBookmark(key)
            false
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    itemKey = key,
                    itemType = itemType,
                    itemId = itemId,
                    titlePreview = titlePreview,
                    subtitlePreview = subtitlePreview,
                    savedAt = System.currentTimeMillis(),
                )
            )
            true
        }
    }

    suspend fun saveSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            dao.insertSearchQuery(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun resetAllUserProgress() = withContext(Dispatchers.IO) {
        dao.clearAllUserAnswers()
        dao.clearAllQuizResults()
        dao.clearAllBookmarks()
        dao.clearAllDailyChallenges()
        dao.clearAllSimulatorResults()
        dao.resetLessonsProgress()
        dao.resetSignsViewed()
        dao.resetSituationsProgress()
        dao.resetAchievementsProgress()
        prefs.resetLearningStatsKeepAppearance()
    }

    // --- Offline AI Driving Teacher Reasoning & Search Engine ---
    suspend fun askAiDrivingTeacher(userPrompt: String): AiTeacherReply = withContext(Dispatchers.IO) {
        val clean = userPrompt.trim().lowercase()
        val guides = getStaticGuides()

        // 1. Score static verified Algerian rule topics
        var bestTopic: AiTeacherTopic? = null
        var bestScore = 0
        for (topic in guides.aiTeacherTopics) {
            var s = 0
            for (kw in topic.keywords) {
                if (clean.contains(kw.lowercase())) s += 3
            }
            topic.question.split(" ").filter { it.length > 3 }.forEach { word ->
                if (clean.contains(word)) s += 1
            }
            if (s > bestScore) {
                bestScore = s
                bestTopic = topic
            }
        }

        if (bestTopic != null && bestScore >= 2) {
            return@withContext AiTeacherReply(
                matchedTopicTitle = bestTopic.question,
                legalRuleText = bestTopic.legalRule,
                practicalAdviceText = bestTopic.practicalAdvice,
                verificationNote = "مصدر المعلومة: ملخص تعليمي مستند إلى قانون المرور الجزائري (القانون 01-14 المعدل بـ 17-05 والمرسوم التنفيذي 04-381)."
            )
        }

        // 2. Search traffic signs & lessons & questions in Room DB for specific sign/rule matches
        val tokens = clean.split(" ", "؟", "?", "،").map { it.trim() }.filter { it.length >= 3 }
        for (tok in tokens) {
            val matchedSigns = dao.searchSigns(tok)
            if (matchedSigns.isNotEmpty()) {
                val sign = matchedSigns.first()
                return@withContext AiTeacherReply(
                    matchedTopicTitle = "إشارة المرور: ${sign.nameAr} (${sign.nameFr})",
                    legalRuleText = "الدلالة والقاعدة: ${sign.meaning}\n${sign.relatedRule}",
                    practicalAdviceText = "ما يجب على السائق فعله: ${sign.driverAction}\nمثال تطبيقي: ${sign.realExample}",
                    verificationNote = "معلومة مستخرجة من مكتبة إشارات المرور الجزائرية المعتمدة داخل التطبيق (تعمل بدون إنترنت)."
                )
            }
            val matchedLessons = dao.searchLessons(tok)
            if (matchedLessons.isNotEmpty()) {
                val les = matchedLessons.first()
                return@withContext AiTeacherReply(
                    matchedTopicTitle = "درس: ${les.titleAr}",
                    legalRuleText = "${les.importantLegalNote}\n${les.summary}",
                    practicalAdviceText = "${les.detailedExplanation}\nمثال عملي: ${les.practicalExample}",
                    verificationNote = "معلومة مستخرجة من مركز التعلم المحلي (المرجع القانوني مبيّن ومفصول عن الشرح التعليمي)."
                )
            }
        }

        AiTeacherReply(
            matchedTopicTitle = "المعلم الذكي لقانون المرور الجزائري (وضع عدم الاتصال)",
            legalRuleText = "لم أجد تطابقاً مباشراً مع نص سؤالك في القواعد الموثقة، ولأمانة المحتوى القانوني لا أقوم بتأليف قواعد غير موثقة. يمكنك سؤالي عن: الأولوية في الدوار، إشارة قف وأترك المرور، السرعة في المطر والرخصة الاختبارية (80)، التجاوز، الفرق بين التوقف والوقوف، الأضواء والضباب، الوثائق، أو الإسعافات الأولية.",
            practicalAdviceText = "جرّب كتابة كلمة مفتاحية واضحة مثل: «الأولوية في الدوار» أو «السرعة في المطر» أو «الفرق بين التوقف والوقوف» أو اسم أي إشارة مرور.",
            verificationNote = "ملاحظة: يعمل المعلم الذكي محلياً بالكامل بدون إنترنت لضمان عدم اختلاق أي نصوص قانونية غير موثقة."
        )
    }

    private suspend fun evaluateAndUnlockAchievements(
        latestScorePct: Int,
        latestTotalQ: Int,
        isOfficialSim: Boolean,
        currentStreak: Int,
        todayDateKey: String = UserPreferencesRepository.todayKey(),
    ) {
        val currentList = dao.getAllAchievements()
        if (currentList.isEmpty()) return

        // Gather stats cleanly
        val allQuestions = dao.getAllQuestions().associateBy { it.id }
        var totalDistinctAnswered = 0
        var signsCorrect = 0
        var prioCorrect = 0
        for (q in allQuestions.values) {
            val ua = dao.getUserAnswer(q.id) ?: continue
            totalDistinctAnswered++
            if (ua.isCorrect) {
                if (q.category == "traffic_signs") signsCorrect++
                if (q.category == "priority" || q.category == "intersections") prioCorrect++
            }
        }

        val completedLessons = dao.getAllLessons().count { it.isCompleted }
        val totalQuizzesDone = dao.countQuizResults()
        val totalSimRunsDone = dao.countSimulatorResults()
        val totalDailyClaimed = dao.countClaimedDailyChallenges()
        val now = System.currentTimeMillis()
        var bonusXp = 0

        val updated = currentList.map { ach ->
            val progressVal = when (ach.id) {
                "first_quiz" -> maxOf(ach.currentValue, if (totalQuizzesDone > 0) 1 else 0)
                "first_100_q" -> totalDistinctAnswered
                "ten_quizzes" -> totalQuizzesDone
                "perfect_score" -> maxOf(ach.currentValue, if (latestTotalQ >= 10 && latestScorePct == 100) 1 else 0)
                "streak_7" -> maxOf(ach.currentValue, currentStreak)
                "streak_30" -> maxOf(ach.currentValue, currentStreak)
                "signs_expert" -> signsCorrect
                "priority_king" -> prioCorrect
                "flawless_run" -> maxOf(ach.currentValue, if (isOfficialSim && latestScorePct >= 95) 1 else 0)
                "pro_learner" -> completedLessons
                "sim_driver" -> totalSimRunsDone
                "daily_hero" -> totalDailyClaimed
                else -> ach.currentValue
            }
            val shouldUnlock = !ach.isUnlocked && progressVal >= ach.targetValue
            if (shouldUnlock) {
                bonusXp += ach.xpReward
            }
            ach.copy(
                currentValue = progressVal.coerceAtMost(ach.targetValue),
                isUnlocked = ach.isUnlocked || shouldUnlock,
                unlockedAt = if (shouldUnlock) now else ach.unlockedAt,
            )
        }
        dao.upsertAchievements(updated)
        if (bonusXp > 0) {
            prefs.addXpAndRecordActivity(bonusXp, todayDateKey)
        }
    }
}
