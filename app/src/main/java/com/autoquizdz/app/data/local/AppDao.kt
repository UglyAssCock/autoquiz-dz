package com.autoquizdz.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class WrongQuestionTuple(
    val id: Int,
    val code: String,
    val category: String,
    val difficulty: String,
    val lessonId: Int,
    val signId: String,
    val diagramType: String,
    val questionAr: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanationAr: String,
    val wrongCount: Int,
    val attemptsCount: Int,
    val lastAnsweredAt: Long,
    val mastered: Boolean,
)

data class CategoryAccuracyTuple(
    val category: String,
    val totalAnswered: Int,
    val correctAnswered: Int,
)

@Dao
interface AppDao {

    // --- Seeding ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestionsIgnore(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSignsIgnore(items: List<TrafficSignEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessonsIgnore(items: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSituationsIgnore(items: List<RoadSituationEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(items: List<AchievementEntity>)

    // --- Questions ---
    @Query("SELECT COUNT(*) FROM questions")
    suspend fun countQuestions(): Int

    @Query("SELECT COUNT(*) FROM questions")
    fun observeQuestionsCount(): Flow<Int>

    @Query("SELECT * FROM questions ORDER BY id ASC")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionById(id: Int): QuestionEntity?

    @Query("SELECT * FROM questions WHERE category = :category")
    suspend fun getQuestionsByCategory(category: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE difficulty = :difficulty")
    suspend fun getQuestionsByDifficulty(difficulty: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE lessonId = :lessonId")
    suspend fun getQuestionsByLesson(lessonId: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE signId = :signId")
    suspend fun getQuestionsBySign(signId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE questionAr LIKE '%' || :query || '%' OR explanationAr LIKE '%' || :query || '%' LIMIT 60")
    suspend fun searchQuestions(query: String): List<QuestionEntity>

    @Query("""
        SELECT q.* FROM questions q
        LEFT JOIN user_answers ua ON q.id = ua.questionId
        WHERE ua.questionId IS NULL
        LIMIT :limit
    """)
    suspend fun getUnansweredQuestions(limit: Int): List<QuestionEntity>

    // --- Traffic Signs ---
    @Query("SELECT COUNT(*) FROM traffic_signs")
    suspend fun countSigns(): Int

    @Query("SELECT * FROM traffic_signs ORDER BY orderIndex ASC")
    fun observeAllSigns(): Flow<List<TrafficSignEntity>>

    @Query("SELECT * FROM traffic_signs ORDER BY orderIndex ASC")
    suspend fun getAllSigns(): List<TrafficSignEntity>

    @Query("SELECT * FROM traffic_signs WHERE id = :signId LIMIT 1")
    suspend fun getSignById(signId: String): TrafficSignEntity?

    @Query("SELECT * FROM traffic_signs WHERE lastViewedAt > 0 ORDER BY lastViewedAt DESC LIMIT 12")
    fun observeRecentlyViewedSigns(): Flow<List<TrafficSignEntity>>

    @Query("UPDATE traffic_signs SET lastViewedAt = :timestamp WHERE id = :signId")
    suspend fun markSignViewed(signId: String, timestamp: Long)

    @Query("""
        SELECT * FROM traffic_signs
        WHERE nameAr LIKE '%' || :query || '%'
           OR nameFr LIKE '%' || :query || '%'
           OR meaning LIKE '%' || :query || '%'
        ORDER BY orderIndex ASC
    """)
    suspend fun searchSigns(query: String): List<TrafficSignEntity>

    // --- Lessons ---
    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun countLessons(): Int

    @Query("SELECT * FROM lessons ORDER BY orderIndex ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY orderIndex ASC")
    suspend fun getAllLessons(): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonById(lessonId: Int): LessonEntity?

    @Query("SELECT * FROM lessons WHERE lastStudiedAt > 0 ORDER BY lastStudiedAt DESC LIMIT 5")
    fun observeRecentLessons(): Flow<List<LessonEntity>>

    @Query("UPDATE lessons SET isCompleted = :completed, completedAt = :timestamp, lastStudiedAt = :timestamp WHERE id = :lessonId")
    suspend fun setLessonCompleted(lessonId: Int, completed: Boolean, timestamp: Long)

    @Query("UPDATE lessons SET lastStudiedAt = :timestamp WHERE id = :lessonId")
    suspend fun touchLessonStudied(lessonId: Int, timestamp: Long)

    @Query("""
        SELECT * FROM lessons
        WHERE titleAr LIKE '%' || :query || '%'
           OR summary LIKE '%' || :query || '%'
           OR detailedExplanation LIKE '%' || :query || '%'
        ORDER BY orderIndex ASC
    """)
    suspend fun searchLessons(query: String): List<LessonEntity>

    // --- Road Situations ---
    @Query("SELECT COUNT(*) FROM road_situations")
    suspend fun countSituations(): Int

    @Query("SELECT * FROM road_situations ORDER BY id ASC")
    fun observeAllSituations(): Flow<List<RoadSituationEntity>>

    @Query("UPDATE road_situations SET isSolved = 1, selectedOption = :selectedOption WHERE id = :id")
    suspend fun markSituationSolved(id: Int, selectedOption: Int)

    // --- User Answers & Wrong Answers Review ---
    @Query("SELECT * FROM user_answers")
    fun observeAllUserAnswers(): Flow<List<UserAnswerEntity>>

    @Query("SELECT * FROM user_answers WHERE questionId = :questionId LIMIT 1")
    suspend fun getUserAnswer(questionId: Int): UserAnswerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserAnswer(entity: UserAnswerEntity)

    @Query("""
        SELECT q.id, q.code, q.category, q.difficulty, q.lessonId, q.signId, q.diagramType,
               q.questionAr, q.optionA, q.optionB, q.optionC, q.optionD, q.correctIndex, q.explanationAr,
               ua.wrongCount, ua.attemptsCount, ua.lastAnsweredAt, ua.mastered
        FROM questions q
        INNER JOIN user_answers ua ON q.id = ua.questionId
        WHERE ua.inWrongReview = 1
        ORDER BY ua.wrongCount DESC, ua.lastAnsweredAt DESC
    """)
    fun observeWrongQuestions(): Flow<List<WrongQuestionTuple>>

    @Query("""
        SELECT q.* FROM questions q
        INNER JOIN user_answers ua ON q.id = ua.questionId
        WHERE ua.inWrongReview = 1
        ORDER BY ua.wrongCount DESC, ua.lastAnsweredAt DESC
    """)
    suspend fun getWrongQuestionsForQuiz(): List<QuestionEntity>

    @Query("UPDATE user_answers SET mastered = 1, inWrongReview = 0 WHERE questionId = :questionId")
    suspend fun markQuestionMastered(questionId: Int)

    @Query("UPDATE user_answers SET inWrongReview = 0 WHERE questionId = :questionId")
    suspend fun removeFromWrongReview(questionId: Int)

    @Query("""
        SELECT q.category AS category,
               COUNT(ua.questionId) AS totalAnswered,
               SUM(CASE WHEN ua.isCorrect = 1 THEN 1 ELSE 0 END) AS correctAnswered
        FROM user_answers ua
        INNER JOIN questions q ON q.id = ua.questionId
        GROUP BY q.category
    """)
    fun observeCategoryAccuracy(): Flow<List<CategoryAccuracyTuple>>

    // --- Quiz & Exam Results ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizResult(result: QuizResultEntity): Long

    @Query("SELECT * FROM quiz_results ORDER BY completedAt DESC")
    fun observeQuizResults(): Flow<List<QuizResultEntity>>

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE itemKey = :itemKey)")
    fun observeIsBookmarked(itemKey: String): Flow<Boolean>

    @Query("SELECT * FROM bookmarks WHERE itemKey = :itemKey LIMIT 1")
    suspend fun getBookmark(itemKey: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE itemKey = :itemKey")
    suspend fun deleteBookmark(itemKey: String)

    // --- Achievements ---
    @Query("SELECT * FROM achievements ORDER BY isUnlocked DESC, xpReward ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievements(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    // --- Daily Challenge ---
    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyChallenge(dateKey: String): Flow<DailyChallengeEntity?>

    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyChallenge(dateKey: String): DailyChallengeEntity?

    @Query("SELECT COUNT(*) FROM daily_challenges WHERE isClaimed = 1")
    suspend fun countClaimedDailyChallenges(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyChallenge(entity: DailyChallengeEntity)

    // --- Simulator Results ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSimulatorResult(entity: SimulatorResultEntity): Long

    @Query("SELECT * FROM simulator_results ORDER BY completedAt DESC")
    fun observeSimulatorResults(): Flow<List<SimulatorResultEntity>>

    @Query("SELECT COUNT(*) FROM simulator_results")
    suspend fun countSimulatorResults(): Int

    @Query("SELECT COUNT(*) FROM quiz_results")
    suspend fun countQuizResults(): Int

    // --- Search History ---
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchQuery(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // --- Progress Reset (Preserves educational content, clears user activity) ---
    @Query("DELETE FROM user_answers")
    suspend fun clearAllUserAnswers()

    @Query("DELETE FROM quiz_results")
    suspend fun clearAllQuizResults()

    @Query("DELETE FROM bookmarks")
    suspend fun clearAllBookmarks()

    @Query("DELETE FROM daily_challenges")
    suspend fun clearAllDailyChallenges()

    @Query("DELETE FROM simulator_results")
    suspend fun clearAllSimulatorResults()

    @Query("UPDATE lessons SET isCompleted = 0, completedAt = 0, lastStudiedAt = 0")
    suspend fun resetLessonsProgress()

    @Query("UPDATE traffic_signs SET lastViewedAt = 0")
    suspend fun resetSignsViewed()

    @Query("UPDATE road_situations SET isSolved = 0, selectedOption = -1")
    suspend fun resetSituationsProgress()

    @Query("UPDATE achievements SET currentValue = 0, isUnlocked = 0, unlockedAt = 0")
    suspend fun resetAchievementsProgress()
}
