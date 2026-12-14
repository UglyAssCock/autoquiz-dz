package com.autoquizdz.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["code"], unique = true),
        Index(value = ["category"]),
        Index(value = ["difficulty"]),
        Index(value = ["lessonId"]),
        Index(value = ["signId"]),
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: Int,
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
    val sourceType: String,
) {
    fun optionsList(): List<String> = buildList {
        add(optionA)
        add(optionB)
        add(optionC)
        if (optionD.isNotBlank()) add(optionD)
    }
}

@Entity(
    tableName = "traffic_signs",
    indices = [Index(value = ["category"])]
)
data class TrafficSignEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    val category: String,
    val visualCode: String,
    val nameAr: String,
    val nameFr: String,
    val meaning: String,
    val purpose: String,
    val driverAction: String,
    val realExample: String,
    val relatedRule: String,
    val commonExamQuestion: String,
    val relatedSignIds: String,
    val lastViewedAt: Long = 0L,
)

@Entity(
    tableName = "lessons",
    indices = [Index(value = ["level"]), Index(value = ["category"])]
)
data class LessonEntity(
    @PrimaryKey val id: Int,
    val orderIndex: Int,
    val titleAr: String,
    val level: String,
    val category: String,
    val summary: String,
    val detailedExplanation: String,
    val importantLegalNote: String,
    val practicalExample: String,
    val relatedSignIds: String,
    val illustrationType: String,
    val isCompleted: Boolean = false,
    val completedAt: Long = 0L,
    val lastStudiedAt: Long = 0L,
)

@Entity(tableName = "road_situations")
data class RoadSituationEntity(
    @PrimaryKey val id: Int,
    val titleAr: String,
    val diagramType: String,
    val category: String,
    val descriptionAr: String,
    val questionAr: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanationAr: String,
    val isSolved: Boolean = false,
    val selectedOption: Int = -1,
) {
    fun optionsList(): List<String> = listOf(optionA, optionB, optionC, optionD).filter { it.isNotBlank() }
}

@Entity(
    tableName = "user_answers",
    indices = [Index(value = ["inWrongReview"]), Index(value = ["isCorrect"])]
)
data class UserAnswerEntity(
    @PrimaryKey val questionId: Int,
    val selectedOption: Int,
    val isCorrect: Boolean,
    val attemptsCount: Int,
    val wrongCount: Int,
    val mastered: Boolean,
    val inWrongReview: Boolean,
    val lastAnsweredAt: Long,
)

@Entity(
    tableName = "quiz_results",
    indices = [Index(value = ["completedAt"]), Index(value = ["isOfficialSim"])]
)
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeKey: String,
    val modeTitleAr: String,
    val isOfficialSim: Boolean,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val scorePercent: Int,
    val durationSeconds: Int,
    val categoryBreakdownJson: String,
    val completedAt: Long,
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["itemType"])]
)
data class BookmarkEntity(
    @PrimaryKey val itemKey: String, // e.g., "QUESTION:12", "SIGN:S001", "LESSON:3", "SITUATION:5"
    val itemType: String,
    val itemId: String,
    val titlePreview: String,
    val subtitlePreview: String,
    val savedAt: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val iconKey: String,
    val targetValue: Int,
    val currentValue: Int,
    val xpReward: Int,
    val isUnlocked: Boolean,
    val unlockedAt: Long = 0L,
)

@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val challengeType: String,
    val titleAr: String,
    val targetCount: Int,
    val completedCount: Int,
    val scorePercent: Int,
    val xpAwarded: Int,
    val isClaimed: Boolean,
    val completedAt: Long = 0L,
)

@Entity(
    tableName = "simulator_results",
    indices = [Index(value = ["completedAt"])]
)
data class SimulatorResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeKey: String,
    val scenarioId: Int,
    val scenarioTitleAr: String,
    val score: Int,
    val maxScore: Int,
    val mistakesCount: Int,
    val rulesPassed: Int,
    val durationSeconds: Int,
    val completedAt: Long,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

data class DictionaryTerm(
    val id: Int,
    val termAr: String,
    val termFr: String,
    val category: String,
    val definitionAr: String,
)

data class GuideChapter(
    val id: String,
    val titleAr: String,
    val badgeOrRef: String,
    val contentAr: String,
)

data class AiTeacherTopic(
    val keywords: List<String>,
    val question: String,
    val legalRule: String,
    val practicalAdvice: String,
)
