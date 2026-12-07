package com.example.adaptivesleep.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Singleton Room Database for AdaptiveSleep local session, N-of-1 experiment,
 * TMR memory deck, Dormio hypnagogic insight, and morning cognitive check persistence.
 */
@Database(
    entities = [
        SleepSessionEntity::class,
        SleepExperimentEntity::class,
        TmrCardEntity::class,
        HypnagogicInsightEntity::class,
        CognitiveCheckEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AdaptiveSleepDatabase : RoomDatabase() {

    abstract fun sleepSessionDao(): SleepSessionDao
    abstract fun sleepExperimentDao(): SleepExperimentDao
    abstract fun tmrCardDao(): TmrCardDao
    abstract fun hypnagogicInsightDao(): HypnagogicInsightDao
    abstract fun cognitiveCheckDao(): CognitiveCheckDao

    companion object {
        @Volatile
        private var INSTANCE: AdaptiveSleepDatabase? = null

        /**
         * Non-destructive migration from schema v1 -> v2 preserving all previously logged sessions.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN hrvProtocol TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN outputTransducer TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN resonanceBpm REAL NOT NULL DEFAULT 6.0")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN confounderTags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN experimentId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN experimentArm TEXT DEFAULT NULL")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sleep_experiments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `armAProtocol` TEXT NOT NULL,
                        `armBProtocol` TEXT NOT NULL,
                        `targetNightsPerArm` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Non-destructive migration from schema v2 -> v3 adding REM-Shield/TMR session columns
         * and local Cognitive Sleep Lab tables (tmr_cards, hypnagogic_insights, cognitive_checks).
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN remShieldEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN remShieldProtectedSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN tmrCuesDelivered INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tmr_cards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `frontPrompt` TEXT NOT NULL,
                        `backAnswer` TEXT NOT NULL,
                        `cueWord` TEXT NOT NULL,
                        `motifKey` TEXT NOT NULL,
                        `isArmedForTonight` INTEGER NOT NULL,
                        `assignedToCuedArm` INTEGER NOT NULL,
                        `timesCuedOvernight` INTEGER NOT NULL,
                        `lastRecallResult` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hypnagogic_insights` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `problemPrompt` TEXT NOT NULL,
                        `capturedInsight` TEXT NOT NULL,
                        `napDurationSeconds` INTEGER NOT NULL,
                        `cyclesCompleted` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cognitive_checks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `cuedRecalled` INTEGER NOT NULL,
                        `cuedTotal` INTEGER NOT NULL,
                        `uncuedRecalled` INTEGER NOT NULL,
                        `uncuedTotal` INTEGER NOT NULL,
                        `fluidAccuracyPercent` INTEGER NOT NULL,
                        `avgReactionMs` INTEGER NOT NULL,
                        `fluidReadinessScore` INTEGER NOT NULL,
                        `linkedSessionId` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AdaptiveSleepDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AdaptiveSleepDatabase::class.java,
                    "adaptive_sleep.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
