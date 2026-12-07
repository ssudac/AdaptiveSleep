package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.adaptivesleep.data.local.AdaptiveSleepDatabase
import com.example.adaptivesleep.data.local.CognitiveCheckEntity
import com.example.adaptivesleep.data.local.CognitiveLabRepository
import com.example.adaptivesleep.data.local.SleepExperimentDao
import com.example.adaptivesleep.data.local.SleepExperimentEntity
import com.example.adaptivesleep.data.local.SleepSessionDao
import com.example.adaptivesleep.data.local.SleepSessionEntity
import com.example.adaptivesleep.data.model.BedtimeConfounder
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.data.model.TmrAcousticMotif
import com.example.adaptivesleep.data.model.TransducerType
import com.example.adaptivesleep.ui.AdaptiveSleepViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SleepSessionDaoTest {

    private lateinit var database: AdaptiveSleepDatabase
    private lateinit var dao: SleepSessionDao
    private lateinit var experimentDao: SleepExperimentDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AdaptiveSleepDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.sleepSessionDao()
        experimentDao = database.sleepExperimentDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun sampleSession(
        endTimeMillis: Long,
        durationSeconds: Long = 27000L,
        avgHrvRmssd: Double = 62.5,
        therapyMode: String = SleepTherapyMode.HRV_BOOST.name,
        hrvProtocol: String = HrvBoostProtocol.SWA_PINK_PULSES.name,
        outputTransducer: String = TransducerType.OPEN_SPEAKERS.name,
        confounderTags: String = "",
        experimentId: Long? = null,
        experimentArm: String? = null
    ) = SleepSessionEntity(
        startTimeMillis = endTimeMillis - durationSeconds * 1000L,
        endTimeMillis = endTimeMillis,
        durationSeconds = durationSeconds,
        avgHeartRateBpm = 56,
        minHeartRateBpm = 49,
        avgHrvRmssd = avgHrvRmssd,
        peakHrvRmssd = avgHrvRmssd + 14.0,
        deepSleepPercent = 24,
        lightSleepPercent = 48,
        remSleepPercent = 22,
        awakePercent = 6,
        therapyMode = therapyMode,
        wakeUpTrigger = "Manual Session Stop",
        hrvProtocol = hrvProtocol,
        outputTransducer = outputTransducer,
        resonanceBpm = 5.5f,
        confounderTags = confounderTags,
        experimentId = experimentId,
        experimentArm = experimentArm
    )

    @Test
    fun `insert and query sessions returns newest first with v2 science metadata`() = runBlocking {
        val older = sampleSession(
            endTimeMillis = 1_700_000_000_000L,
            avgHrvRmssd = 54.0,
            therapyMode = SleepTherapyMode.ADAPTIVE.name,
            hrvProtocol = ""
        )
        val newer = sampleSession(
            endTimeMillis = 1_700_100_000_000L,
            avgHrvRmssd = 68.5,
            therapyMode = SleepTherapyMode.HRV_BOOST.name,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES.name,
            confounderTags = BedtimeConfounder.encodeSet(setOf(BedtimeConfounder.LATE_CAFFEINE))
        )

        dao.insertSession(older)
        dao.insertSession(newer)

        val sessions = dao.getAllSessions().first()
        assertEquals(2, sessions.size)
        assertEquals(68.5, sessions[0].avgHrvRmssd, 0.01)
        assertEquals(HrvBoostProtocol.SWA_PINK_PULSES.name, sessions[0].hrvProtocol)
        assertEquals(5.5f, sessions[0].resonanceBpm, 0.01f)
        assertEquals(setOf(BedtimeConfounder.LATE_CAFFEINE), BedtimeConfounder.decodeSet(sessions[0].confounderTags))
        assertEquals(54.0, sessions[1].avgHrvRmssd, 0.01)
    }

    @Test
    fun `getSessionsSince filters out sessions older than threshold`() = runBlocking {
        dao.insertSession(sampleSession(endTimeMillis = 1_000_000L, avgHrvRmssd = 48.0))
        dao.insertSession(sampleSession(endTimeMillis = 5_000_000L, avgHrvRmssd = 61.0))
        dao.insertSession(sampleSession(endTimeMillis = 9_000_000L, avgHrvRmssd = 71.0))

        val recent = dao.getSessionsSince(4_000_000L).first()
        assertEquals(2, recent.size)
        assertEquals(9_000_000L, recent[0].endTimeMillis)
        assertEquals(5_000_000L, recent[1].endTimeMillis)
    }

    @Test
    fun `deleteSessionById removes only targeted session`() = runBlocking {
        val firstId = dao.insertSession(sampleSession(endTimeMillis = 1_000_000L, avgHrvRmssd = 50.0))
        val secondId = dao.insertSession(sampleSession(endTimeMillis = 2_000_000L, avgHrvRmssd = 64.0))

        dao.deleteSessionById(firstId)

        val remaining = dao.getAllSessions().first()
        assertEquals(1, remaining.size)
        assertEquals(secondId, remaining.first().id)

        dao.clearAllSessions()
        assertTrue(dao.getAllSessions().first().isEmpty())
    }

    @Test
    fun `sleep experiment dao and n-of-1 stats separate clean nights from confounders`() = runBlocking {
        val expId = experimentDao.insertExperiment(
            SleepExperimentEntity(
                title = "SWA vs Baseline",
                armAProtocol = HrvBoostProtocol.SWA_PINK_PULSES.name,
                armBProtocol = HrvBoostProtocol.BASELINE_CONTROL.name,
                targetNightsPerArm = 4,
                isActive = true
            )
        )

        val active = experimentDao.getActiveExperiment().first()
        assertNotNull(active)
        assertEquals(expId, active?.id)

        // Arm A: 1 clean night (72ms) + 1 alcohol night (42ms)
        dao.insertSession(
            sampleSession(
                endTimeMillis = 1_000_000L,
                avgHrvRmssd = 72.0,
                hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES.name,
                confounderTags = "",
                experimentId = expId,
                experimentArm = "A"
            )
        )
        dao.insertSession(
            sampleSession(
                endTimeMillis = 2_000_000L,
                avgHrvRmssd = 42.0,
                hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES.name,
                confounderTags = BedtimeConfounder.ALCOHOL.name,
                experimentId = expId,
                experimentArm = "A"
            )
        )
        // Arm B: 1 clean night (60ms)
        dao.insertSession(
            sampleSession(
                endTimeMillis = 3_000_000L,
                avgHrvRmssd = 60.0,
                hrvProtocol = HrvBoostProtocol.BASELINE_CONTROL.name,
                confounderTags = "",
                experimentId = expId,
                experimentArm = "B"
            )
        )

        val allSessions = dao.getAllSessions().first()
        val stats = AdaptiveSleepViewModel.computeExperimentStats(active!!, allSessions)

        // Arm A has 2 nights vs Arm B 1 night -> Next scheduled arm must balance to "B"
        assertEquals("B", stats.nextArm)
        assertEquals(HrvBoostProtocol.BASELINE_CONTROL, stats.nextProtocol)
        // All nights avg: Arm A = 57.0 vs Arm B = 60.0 (-3.0ms)
        assertEquals(-3.0, stats.allNightsDeltaMs!!, 0.05)
        // Clean nights only: Arm A = 72.0 vs Arm B = 60.0 (+12.0ms true lift!)
        assertEquals(12.0, stats.cleanNightsDeltaMs!!, 0.05)

        experimentDao.completeExperiment(expId, 9_999_999L)
        assertNull(experimentDao.getActiveExperiment().first())
    }

    @Test
    fun `migration 1 to 2 preserves existing v1 sleep sessions and adds sleep_experiments table`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_adaptive_sleep.db"
        context.deleteDatabase(dbName)

        // Build a genuine v1 schema database with 1 row
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `sleep_sessions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `startTimeMillis` INTEGER NOT NULL,
                            `endTimeMillis` INTEGER NOT NULL,
                            `durationSeconds` INTEGER NOT NULL,
                            `avgHeartRateBpm` INTEGER NOT NULL,
                            `minHeartRateBpm` INTEGER NOT NULL,
                            `avgHrvRmssd` REAL NOT NULL,
                            `peakHrvRmssd` REAL NOT NULL,
                            `deepSleepPercent` INTEGER NOT NULL,
                            `lightSleepPercent` INTEGER NOT NULL,
                            `remSleepPercent` INTEGER NOT NULL,
                            `awakePercent` INTEGER NOT NULL,
                            `therapyMode` TEXT NOT NULL,
                            `wakeUpTrigger` TEXT NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO sleep_sessions (
                            startTimeMillis, endTimeMillis, durationSeconds, avgHeartRateBpm,
                            minHeartRateBpm, avgHrvRmssd, peakHrvRmssd, deepSleepPercent,
                            lightSleepPercent, remSleepPercent, awakePercent, therapyMode, wakeUpTrigger
                        ) VALUES (1000, 2000, 3600, 58, 50, 66.0, 80.0, 25, 50, 20, 5, 'HRV_BOOST', 'Manual')
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        // Trigger onCreate at schema version 1, then close so Room performs the real 1 -> 2 migration
        rawDb.close()
        helper.close()

        // Reopen with Room v3: Room runs MIGRATION_1_2 -> MIGRATION_2_3 and validates schema!
        val migratedDb = Room.databaseBuilder(context, AdaptiveSleepDatabase::class.java, dbName)
            .addMigrations(AdaptiveSleepDatabase.MIGRATION_1_2, AdaptiveSleepDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val sessions = migratedDb.sleepSessionDao().getAllSessions().first()
            assertEquals(1, sessions.size)
            assertEquals(66.0, sessions[0].avgHrvRmssd, 0.01)
            assertEquals(6.0f, sessions[0].resonanceBpm, 0.01f)
            assertEquals("", sessions[0].confounderTags)
            assertTrue(sessions[0].remShieldEnabled)
            assertEquals(0L, sessions[0].remShieldProtectedSeconds)
            assertEquals(0, sessions[0].tmrCuesDelivered)

            val insertedExpId = migratedDb.sleepExperimentDao().insertExperiment(
                SleepExperimentEntity(
                    title = "Post-Migration Study",
                    armAProtocol = HrvBoostProtocol.SWA_PINK_PULSES.name,
                    armBProtocol = HrvBoostProtocol.BASELINE_CONTROL.name
                )
            )
            assertTrue(insertedExpId > 0L)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `migration 2 to 3 preserves v2 sessions and creates cognitive lab tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_to_v3_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `sleep_sessions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `startTimeMillis` INTEGER NOT NULL,
                            `endTimeMillis` INTEGER NOT NULL,
                            `durationSeconds` INTEGER NOT NULL,
                            `avgHeartRateBpm` INTEGER NOT NULL,
                            `minHeartRateBpm` INTEGER NOT NULL,
                            `avgHrvRmssd` REAL NOT NULL,
                            `peakHrvRmssd` REAL NOT NULL,
                            `deepSleepPercent` INTEGER NOT NULL,
                            `lightSleepPercent` INTEGER NOT NULL,
                            `remSleepPercent` INTEGER NOT NULL,
                            `awakePercent` INTEGER NOT NULL,
                            `therapyMode` TEXT NOT NULL,
                            `wakeUpTrigger` TEXT NOT NULL,
                            `hrvProtocol` TEXT NOT NULL,
                            `outputTransducer` TEXT NOT NULL,
                            `resonanceBpm` REAL NOT NULL,
                            `confounderTags` TEXT NOT NULL,
                            `experimentId` INTEGER,
                            `experimentArm` TEXT
                        )
                        """.trimIndent()
                    )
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
                    db.execSQL(
                        """
                        INSERT INTO sleep_sessions (
                            startTimeMillis, endTimeMillis, durationSeconds, avgHeartRateBpm,
                            minHeartRateBpm, avgHrvRmssd, peakHrvRmssd, deepSleepPercent,
                            lightSleepPercent, remSleepPercent, awakePercent, therapyMode, wakeUpTrigger,
                            hrvProtocol, outputTransducer, resonanceBpm, confounderTags, experimentId, experimentArm
                        ) VALUES (1000, 9000, 8000, 55, 48, 71.5, 88.0, 28, 46, 22, 4, 'HRV_BOOST', 'Smart Alarm',
                            'SWA_PINK_PULSES', 'HEADPHONES', 5.5, '', NULL, NULL)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        rawDb.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, AdaptiveSleepDatabase::class.java, dbName)
            .addMigrations(AdaptiveSleepDatabase.MIGRATION_1_2, AdaptiveSleepDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val sessions = migratedDb.sleepSessionDao().getAllSessions().first()
            assertEquals(1, sessions.size)
            assertEquals(71.5, sessions[0].avgHrvRmssd, 0.01)
            assertTrue(sessions[0].remShieldEnabled)
            assertEquals(0L, sessions[0].remShieldProtectedSeconds)
            assertEquals(0, sessions[0].tmrCuesDelivered)

            val repo = CognitiveLabRepository(
                tmrCardDao = migratedDb.tmrCardDao(),
                insightDao = migratedDb.hypnagogicInsightDao(),
                cognitiveCheckDao = migratedDb.cognitiveCheckDao()
            )
            val cardId = repo.addTmrCard("Hippocampus", "Memory consolidation hub", "Hippocampus", TmrAcousticMotif.WARM_FIFTH)
            val insightId = repo.saveHypnagogicInsight("Refactor DSP", "Use double-buffer ring", 480L, 2)
            val checkId = repo.saveCognitiveCheck(
                CognitiveCheckEntity(
                    cuedRecalled = 3,
                    cuedTotal = 3,
                    uncuedRecalled = 1,
                    uncuedTotal = 3,
                    fluidAccuracyPercent = 88,
                    avgReactionMs = 510,
                    fluidReadinessScore = 91
                )
            )
            assertTrue(cardId > 0L)
            assertTrue(insightId > 0L)
            assertTrue(checkId > 0L)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `cognitive lab repository arms balanced 50-50 tmr split and tracks cues, recall, insights, and checks`() = runBlocking {
        val repo = CognitiveLabRepository(
            tmrCardDao = database.tmrCardDao(),
            insightDao = database.hypnagogicInsightDao(),
            cognitiveCheckDao = database.cognitiveCheckDao()
        )

        repeat(6) { idx ->
            repo.addTmrCard(
                frontPrompt = "Concept $idx",
                backAnswer = "Answer $idx",
                cueWord = "Cue$idx",
                motif = TmrAcousticMotif.entries[idx % TmrAcousticMotif.entries.size]
            )
        }

        val initialCards = repo.allTmrCards.first()
        assertEquals(6, initialCards.size)

        val split = repo.armDeckWithBalancedSplit(initialCards)
        val cuedCards = split.filter { it.assignedToCuedArm }
        val uncuedCards = split.filter { !it.assignedToCuedArm }
        assertEquals(3, cuedCards.size)
        assertEquals(3, uncuedCards.size)

        val targetCard = cuedCards.first()
        repo.recordOvernightCueDelivered(targetCard.id)
        repo.recordOvernightCueDelivered(targetCard.id)
        repo.saveRecallResult(targetCard.id, recalled = true)

        val reloaded = repo.allTmrCards.first().first { it.id == targetCard.id }
        assertEquals(2, reloaded.timesCuedOvernight)
        assertEquals("RECALLED", reloaded.lastRecallResult)

        val insightId = repo.saveHypnagogicInsight("Design breakthrough", "Acoustic phase-lock", 620L, 1)
        assertEquals(1, repo.allInsights.first().size)
        repo.deleteInsight(insightId)
        assertTrue(repo.allInsights.first().isEmpty())

        repo.saveCognitiveCheck(
            CognitiveCheckEntity(
                cuedRecalled = 3,
                cuedTotal = 3,
                uncuedRecalled = 2,
                uncuedTotal = 3,
                fluidAccuracyPercent = 90,
                avgReactionMs = 460,
                fluidReadinessScore = 94
            )
        )
        val checks = repo.allCognitiveChecks.first()
        assertEquals(1, checks.size)
        assertEquals(94, checks.first().fluidReadinessScore)
    }
}
