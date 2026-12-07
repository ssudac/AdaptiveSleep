package com.example.adaptivesleep.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity persisting a completed overnight sleep session locally,
 * including acoustic protocol metadata, REM-Shield protected duration, TMR cues delivered,
 * transducer routing, optional bedtime confounders, and N-of-1 Sleep Lab experiment attribution.
 */
@Entity(tableName = "sleep_sessions")
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val avgHeartRateBpm: Int,
    val minHeartRateBpm: Int,
    val avgHrvRmssd: Double,
    val peakHrvRmssd: Double,
    val deepSleepPercent: Int,
    val lightSleepPercent: Int,
    val remSleepPercent: Int,
    val awakePercent: Int,
    val therapyMode: String,
    val wakeUpTrigger: String,
    val hrvProtocol: String = "",
    val outputTransducer: String = "",
    val resonanceBpm: Float = 6.0f,
    val confounderTags: String = "",
    val experimentId: Long? = null,
    val experimentArm: String? = null,
    val remShieldEnabled: Boolean = true,
    val remShieldProtectedSeconds: Long = 0L,
    val tmrCuesDelivered: Int = 0
)
