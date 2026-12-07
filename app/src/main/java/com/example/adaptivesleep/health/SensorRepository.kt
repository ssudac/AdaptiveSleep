package com.example.adaptivesleep.health

import android.content.Context
import android.util.Log
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.data.model.SleepStage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Sensor Repository prioritizing authentic Google Health Connect wearable records.
 * Simulation mode is strictly disabled by default and only activates if explicitly enabled
 * by the user for testing.
 */
class SensorRepository(
    private val context: Context,
    private val healthConnectManager: HealthConnectManager
) {
    private val tag = "SensorRepository"
    private val repositoryScope = CoroutineScope(Dispatchers.Default + Job())

    private val _currentState = MutableStateFlow(
        PhysiologicalState(
            heartRateBpm = 60,
            hrvRmssdMillis = 50.0,
            sleepStage = SleepStage.UNKNOWN,
            baselineRestingHr = 60,
            isLiveHealthConnect = false,
            hasRealDataRecord = false,
            dataSourceDescription = "Connecting to Health Connect...",
            lastRecordTimeFormatted = "Checking..."
        )
    )
    val currentState: StateFlow<PhysiologicalState> = _currentState.asStateFlow()

    // Simulation mode is FALSE by default to strictly pull real data!
    private val _isSimulationMode = MutableStateFlow(false)
    val isSimulationMode: StateFlow<Boolean> = _isSimulationMode.asStateFlow()

    private var pollingJob: Job? = null

    init {
        startPolling()
    }

    fun setSimulationMode(enabled: Boolean) {
        _isSimulationMode.value = enabled
        if (!enabled) {
            // Force immediate check for real Health Connect data
            repositoryScope.launch {
                runHealthConnectCycle()
            }
        }
        startPolling()
    }

    fun setBaselineHr(hr: Int) {
        _currentState.value = _currentState.value.copy(baselineRestingHr = hr)
    }

    fun refreshRealDataNow() {
        repositoryScope.launch {
            runHealthConnectCycle()
        }
    }

    /**
     * Injects a specific physiological stage for testing/demonstration when simulation mode is active.
     */
    fun simulateStage(stage: SleepStage) {
        _isSimulationMode.value = true
        val baseline = _currentState.value.baselineRestingHr
        val (hr, hrv) = when (stage) {
            SleepStage.AWAKE -> Pair(baseline + 16, 32.0)
            SleepStage.LIGHT -> Pair(baseline + 5, 52.0)
            SleepStage.DEEP -> Pair(baseline - 8, 78.0)
            SleepStage.REM -> Pair(baseline + 7, 42.0)
            SleepStage.UNKNOWN -> Pair(baseline, 50.0)
        }
        _currentState.value = PhysiologicalState(
            heartRateBpm = hr,
            hrvRmssdMillis = hrv,
            sleepStage = stage,
            baselineRestingHr = baseline,
            timestampMillis = System.currentTimeMillis(),
            isLiveHealthConnect = false,
            hasRealDataRecord = false,
            dataSourceDescription = "Simulated Demo: ${stage.displayName}",
            lastRecordTimeFormatted = "Demo Mode"
        )
    }

    /**
     * Simulates an arousal / stress event (e.g., sudden heart rate spike).
     */
    fun simulateArousalSpike() {
        _isSimulationMode.value = true
        val baseline = _currentState.value.baselineRestingHr
        _currentState.value = PhysiologicalState(
            heartRateBpm = baseline + 28,
            hrvRmssdMillis = 22.0,
            sleepStage = SleepStage.AWAKE,
            baselineRestingHr = baseline,
            timestampMillis = System.currentTimeMillis(),
            isLiveHealthConnect = false,
            hasRealDataRecord = false,
            dataSourceDescription = "Simulated Stress Arousal (+28 BPM)",
            lastRecordTimeFormatted = "Demo Spike"
        )
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = repositoryScope.launch {
            while (isActive) {
                if (_isSimulationMode.value) {
                    runSimulationCycle()
                    delay(3000L) // 3s micro-cycle in simulation mode
                } else {
                    runHealthConnectCycle()
                    delay(8000L) // 8s polling interval to catch new wearable writes in Health Connect
                }
            }
        }
    }

    private suspend fun runHealthConnectCycle() {
        try {
            val liveData = healthConnectManager.readRecentMetrics(_currentState.value.baselineRestingHr)
            if (liveData != null) {
                _currentState.value = liveData
                Log.d(tag, "Health Connect real data: HR=${liveData.heartRateBpm}, hasRealRecord=${liveData.hasRealDataRecord}, time=${liveData.lastRecordTimeFormatted}")
            } else {
                Log.d(tag, "Health Connect permissions pending or no client available")
            }
        } catch (e: Exception) {
            Log.e(tag, "Health Connect polling exception", e)
        }
    }

    private fun runSimulationCycle() {
        val curr = _currentState.value
        val hrJitter = Random.nextInt(-1, 2)
        val hrvJitter = (Random.nextDouble() - 0.5) * 1.5

        val targetHr = when (curr.sleepStage) {
            SleepStage.AWAKE -> curr.baselineRestingHr + 15
            SleepStage.LIGHT -> curr.baselineRestingHr + 4
            SleepStage.DEEP -> curr.baselineRestingHr - 8
            SleepStage.REM -> curr.baselineRestingHr + 6
            SleepStage.UNKNOWN -> curr.baselineRestingHr
        }

        val newHr = ((curr.heartRateBpm * 0.85) + (targetHr * 0.15)).toInt() + hrJitter
        val clampedHr = newHr.coerceIn(45, 120)
        val newHrv = (curr.hrvRmssdMillis + hrvJitter).coerceIn(15.0, 110.0)

        _currentState.value = curr.copy(
            heartRateBpm = clampedHr,
            hrvRmssdMillis = newHrv,
            timestampMillis = System.currentTimeMillis()
        )
    }
}
