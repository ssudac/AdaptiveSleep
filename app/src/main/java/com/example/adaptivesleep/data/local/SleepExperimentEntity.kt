package com.example.adaptivesleep.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a personal N-of-1 multi-night A/B sleep acoustic experiment.
 */
@Entity(tableName = "sleep_experiments")
data class SleepExperimentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val armAProtocol: String,
    val armBProtocol: String,
    val targetNightsPerArm: Int = 4,
    val isActive: Boolean = true,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)
