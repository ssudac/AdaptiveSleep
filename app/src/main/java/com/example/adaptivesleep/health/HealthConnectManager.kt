package com.example.adaptivesleep.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.data.model.SleepStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Manages Google Health Connect interactions: permissions, availability checks,
 * read queries for real wearable vitals, and change-token listeners.
 */
class HealthConnectManager(private val context: Context) {

    private val tag = "HealthConnectManager"

    val healthConnectClient: HealthConnectClient? by lazy {
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
    )

    fun isSdkAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(): Boolean = withContext(Dispatchers.IO) {
        val client = healthConnectClient ?: return@withContext false
        try {
            val granted = client.permissionController.getGrantedPermissions()
            permissions.all { it in granted }
        } catch (e: Exception) {
            Log.e(tag, "Failed to inspect permissions", e)
            false
        }
    }

    /**
     * Reads genuine physiological records from Health Connect.
     * Searches recent window, with automatic lookback up to 24 hours to accommodate
     * smartwatch batch sync intervals (Fitbit, Samsung Health, Garmin, Pixel Watch).
     */
    suspend fun readRecentMetrics(baselineRestingHr: Int = 60): PhysiologicalState? = withContext(Dispatchers.IO) {
        val client = healthConnectClient ?: return@withContext null
        if (!hasAllPermissions()) return@withContext null

        try {
            val now = Instant.now()

            // 1. Query Heart Rate Records (Check last 2 hours, expand to 24 hours if needed)
            var timeFilter = TimeRangeFilter.between(now.minus(2, ChronoUnit.HOURS), now)
            var hrResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = timeFilter,
                    ascendingOrder = false,
                    pageSize = 30
                )
            )

            if (hrResponse.records.isEmpty()) {
                // Smartwatches often sync in batches every few hours; expand search to last 24h
                timeFilter = TimeRangeFilter.between(now.minus(24, ChronoUnit.HOURS), now)
                hrResponse = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = timeFilter,
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
            }

            var latestSample: HeartRateRecord.Sample? = null
            var originPackage: String? = null

            for (record in hrResponse.records) {
                val bestInRecord = record.samples.maxByOrNull { it.time }
                if (bestInRecord != null) {
                    if (latestSample == null || bestInRecord.time.isAfter(latestSample.time)) {
                        latestSample = bestInRecord
                        originPackage = record.metadata.dataOrigin.packageName
                    }
                }
            }

            // 2. Query HRV RMSSD Records
            val hrvResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateVariabilityRmssdRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(now.minus(24, ChronoUnit.HOURS), now),
                    ascendingOrder = false,
                    pageSize = 10
                )
            )
            val latestHrvRecord = hrvResponse.records.maxByOrNull { it.time }
            val latestHrv = latestHrvRecord?.heartRateVariabilityMillis

            // 3. Query Sleep Session and Stages
            val sleepResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(now.minus(24, ChronoUnit.HOURS), now),
                    ascendingOrder = false,
                    pageSize = 3
                )
            )
            val latestSession = sleepResponse.records.maxByOrNull { it.endTime }

            val detectedStage = latestSession?.stages?.maxByOrNull { it.endTime }?.let { stageRecord ->
                when (stageRecord.stage) {
                    SleepSessionRecord.STAGE_TYPE_AWAKE -> SleepStage.AWAKE
                    SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStage.LIGHT
                    SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.DEEP
                    SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.REM
                    SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStage.AWAKE
                    else -> SleepStage.LIGHT
                }
            } ?: inferSleepStageFromVitals(latestSample?.beatsPerMinute?.toInt(), latestHrv, baselineRestingHr)

            val realHrBpm = latestSample?.beatsPerMinute?.toInt()

            if (realHrBpm != null) {
                val sampleTime = latestSample.time
                val minutesAgo = Duration.between(sampleTime, now).toMinutes()
                val formattedTime = if (minutesAgo < 1) {
                    "Just now"
                } else if (minutesAgo < 60) {
                    "${minutesAgo}m ago"
                } else {
                    DateTimeFormatter.ofPattern("h:mm a")
                        .withZone(ZoneId.systemDefault())
                        .format(sampleTime)
                }

                val sourceName = formatOriginPackage(originPackage)

                PhysiologicalState(
                    heartRateBpm = realHrBpm,
                    hrvRmssdMillis = latestHrv ?: 50.0,
                    sleepStage = detectedStage,
                    baselineRestingHr = baselineRestingHr,
                    timestampMillis = sampleTime.toEpochMilli(),
                    isLiveHealthConnect = true,
                    hasRealDataRecord = true,
                    dataSourceDescription = "Live via $sourceName",
                    lastRecordTimeFormatted = formattedTime
                )
            } else {
                // Connected to Health Connect, but no watch data has been written yet in the last 24h
                PhysiologicalState(
                    heartRateBpm = baselineRestingHr,
                    hrvRmssdMillis = latestHrv ?: 50.0,
                    sleepStage = SleepStage.LIGHT,
                    baselineRestingHr = baselineRestingHr,
                    timestampMillis = System.currentTimeMillis(),
                    isLiveHealthConnect = true,
                    hasRealDataRecord = false,
                    dataSourceDescription = "Health Connect (Awaiting watch sync)",
                    lastRecordTimeFormatted = "No records in last 24h"
                )
            }
        } catch (e: Exception) {
            Log.e(tag, "Error reading Health Connect records", e)
            null
        }
    }

    /**
     * Obtains change token for real-time change polling.
     */
    suspend fun getChangesToken(): String? = withContext(Dispatchers.IO) {
        val client = healthConnectClient ?: return@withContext null
        try {
            client.getChangesToken(
                ChangesTokenRequest(
                    recordTypes = setOf(
                        SleepSessionRecord::class,
                        HeartRateRecord::class,
                        HeartRateVariabilityRmssdRecord::class
                    )
                )
            )
        } catch (e: Exception) {
            Log.e(tag, "Failed to get changes token", e)
            null
        }
    }

    private fun inferSleepStageFromVitals(hr: Int?, hrv: Double?, baselineHr: Int): SleepStage {
        if (hr == null) return SleepStage.UNKNOWN
        val delta = hr - baselineHr
        return when {
            delta >= 10 -> SleepStage.AWAKE
            delta in -2..4 && (hrv ?: 50.0) >= 60.0 -> SleepStage.DEEP
            delta in 3..8 -> SleepStage.REM
            else -> SleepStage.LIGHT
        }
    }

    private fun formatOriginPackage(pkg: String?): String {
        if (pkg == null) return "Smartwatch"
        return when {
            pkg.contains("fitbit", ignoreCase = true) -> "Fitbit"
            pkg.contains("samsung", ignoreCase = true) -> "Samsung Health"
            pkg.contains("google.android.apps.fitness", ignoreCase = true) -> "Google Fit"
            pkg.contains("garmin", ignoreCase = true) -> "Garmin Connect"
            pkg.contains("whoop", ignoreCase = true) -> "Whoop"
            pkg.contains("withings", ignoreCase = true) -> "Withings"
            pkg.contains("oura", ignoreCase = true) -> "Oura"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
