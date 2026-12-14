package com.autoquizdz.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuestionEntity::class,
        TrafficSignEntity::class,
        LessonEntity::class,
        RoadSituationEntity::class,
        UserAnswerEntity::class,
        QuizResultEntity::class,
        BookmarkEntity::class,
        AchievementEntity::class,
        DailyChallengeEntity::class,
        SimulatorResultEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AutoQuizDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AutoQuizDatabase? = null

        // Explicit forward migration template for future database versions
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for v2 schema additions without losing user data
            }
        }

        fun getInstance(context: Context): AutoQuizDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AutoQuizDatabase::class.java,
                    "autoquiz_dz.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
