package com.example.adaptivesleep.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adaptivesleep.audio.AudioOutputRouter
import com.example.adaptivesleep.audio.WhisperCueController
import com.example.adaptivesleep.data.local.AdaptiveSleepDatabase
import com.example.adaptivesleep.data.local.CognitiveCheckEntity
import com.example.adaptivesleep.data.local.CognitiveLabRepository
import com.example.adaptivesleep.data.local.LabPreferencesStore
import com.example.adaptivesleep.data.local.SleepExperimentEntity
import com.example.adaptivesleep.data.local.SleepLabRepository
import com.example.adaptivesleep.data.local.SleepSessionEntity
import com.example.adaptivesleep.data.local.SleepSessionRepository
import com.example.adaptivesleep.data.local.TmrCardEntity
import com.example.adaptivesleep.data.model.AcousticMode
import com.example.adaptivesleep.data.model.AudioSynthesisParams
import com.example.adaptivesleep.data.model.BedtimeConfounder
import com.example.adaptivesleep.data.model.BrainwaveBand
import com.example.adaptivesleep.data.model.DormioNapPhase
import com.example.adaptivesleep.data.model.HrvBoostPhase
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.NoiseType
import com.example.adaptivesleep.data.model.PhysiologicalState
import com.example.adaptivesleep.data.model.RemShieldState
import com.example.adaptivesleep.data.model.SleepStage
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.data.model.SmartAlarmConfig
import com.example.adaptivesleep.data.model.TmrAcousticMotif
import com.example.adaptivesleep.data.model.TransducerType
import com.example.adaptivesleep.data.model.TrendsModeFilter
import com.example.adaptivesleep.data.model.TrendsTimeframe
import com.example.adaptivesleep.engine.AdaptiveMappingEngine
import com.example.adaptivesleep.engine.CognitiveLabEngine
import com.example.adaptivesleep.health.HealthConnectManager
import com.example.adaptivesleep.health.SensorRepository
import com.example.adaptivesleep.service.SleepAudioService
import com.example.adaptivesleep.ui.components.SleepSessionSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * UI State for the AdaptiveSleep Nightstand Experience.
 */
data class AdaptiveSleepUiState(
    val vitals: PhysiologicalState = PhysiologicalState(),
    val synthesisParams: AudioSynthesisParams = AudioSynthesisParams(),
    val therapyMode: SleepTherapyMode = SleepTherapyMode.ADAPTIVE,
    val selectedHrvProtocol: HrvBoostProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
    val personalResonanceBpm: Float = 6.0f,
    val hapticBreathPacerEnabled: Boolean = true,
    val activeConfounderTags: Set<BedtimeConfounder> = emptySet(),
    val hrvWindDownElapsedSeconds: Long = 0L,
    val breathEnvelope: Float = 0.0f,
    val isBreathInhaling: Boolean = true,
    val isSwaPulseWindowActive: Boolean = false,
    val swaPulseEnvelope: Float = 0.0f,
    val cardiacPulseEnvelope: Float = 0.0f,
    val tmrMotifEnvelope: Float = 0.0f,
    val remShieldEnabled: Boolean = true,
    val remShieldProtectedSeconds: Long = 0L,
    val isTmrDeckArmed: Boolean = false,
    val tmrWhisperEnabled: Boolean = true,
    val tmrArmedCuedCount: Int = 0,
    val tmrCuesDeliveredTonight: Int = 0,
    val activeExperimentTonightSummary: String? = null,
    val activeTransducer: TransducerType = TransducerType.HEADPHONES,
    val activeDeviceDescription: String = "Detecting audio device...",
    val manualModeOverride: AcousticMode? = null,
    val isPlaying: Boolean = false,
    val baseCarrierHz: Float = 160.0f,
    val noiseType: NoiseType = NoiseType.PINK,
    val noiseVolume: Float = 0.25f,
    val noiseFilterCutoffHz: Float = 1200.0f,
    val masterVolume: Float = 0.85f,
    val smartAlarmConfig: SmartAlarmConfig = SmartAlarmConfig(),
    val isHealthConnectAvailable: Boolean = false,
    val hasHealthPermissions: Boolean = false,
    val isSimulationMode: Boolean = false,
    val sleepTimerMinutes: Int = 0, // 0 = continuous
    val sessionElapsedSeconds: Long = 0L,
    val isDimmedMode: Boolean = false,
    val sessionSummary: SleepSessionSummary? = null
) {
    val hrvWindDownRemainingSeconds: Long
        get() = (AdaptiveMappingEngine.HRV_WIND_DOWN_DURATION_SECONDS - hrvWindDownElapsedSeconds)
            .coerceAtLeast(0L)
}

/**
 * Reactive UI State for the Room-backed Sleep Trends tab.
 */
data class TrendsUiState(
    val timeframe: TrendsTimeframe = TrendsTimeframe.SEVEN_DAYS,
    val modeFilter: TrendsModeFilter = TrendsModeFilter.ALL,
    val cleanNightsOnly: Boolean = false,
    val sessions: List<SleepSessionEntity> = emptyList(),
    val totalStoredSessions: Int = 0,
    val avgHrvRmssd: Double = 0.0,
    val avgDurationSeconds: Long = 0L,
    val avgDeepSleepPercent: Int = 0,
    val hrvBoostAvgRmssd: Double? = null,
    val adaptiveAvgRmssd: Double? = null,
    val hrvBoostDeltaMs: Double? = null,
    val protocolLeaderboard: List<ProtocolPerformanceSummary> = emptyList(),
    val cognitiveImpact: CognitiveImpactSummary = CognitiveImpactSummary()
)

private data class CalibrationPreviewState(
    val isActive: Boolean = false,
    val testBpm: Float = 6.0f,
    val elapsedSeconds: Long = 0L,
    val breathEnvelope: Float = 0.0f,
    val isInhaling: Boolean = true
)

private data class PreSleepDrillState(
    val isActive: Boolean = false,
    val cardIndex: Int = 0,
    val isAnswerVisible: Boolean = false
)

class AdaptiveSleepViewModel(application: Application) : AndroidViewModel(application) {

    val healthConnectManager = HealthConnectManager(application)
    val sensorRepository = SensorRepository(application, healthConnectManager)
    val audioOutputRouter = AudioOutputRouter(application)
    val dspSynthesizer = SleepAudioService.dspSynthesizer
    val mappingEngine = AdaptiveMappingEngine()

    private val database = AdaptiveSleepDatabase.getInstance(application)
    private val sleepSessionRepository = SleepSessionRepository(database.sleepSessionDao())
    private val sleepLabRepository = SleepLabRepository(database.sleepExperimentDao())
    private val cognitiveLabRepository = CognitiveLabRepository(
        tmrCardDao = database.tmrCardDao(),
        insightDao = database.hypnagogicInsightDao(),
        cognitiveCheckDao = database.cognitiveCheckDao()
    )
    private val labPreferencesStore = LabPreferencesStore(application)
    private val whisperCueController = WhisperCueController(application)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val initialResonanceBpm = labPreferencesStore.getPersonalResonanceBpm()
    private val initialHapticEnabled = labPreferencesStore.isHapticBreathPacerEnabled()
    private val initialProtocol = labPreferencesStore.getDefaultHrvProtocol()
    private val initialRemShieldEnabled = labPreferencesStore.isRemShieldEnabled()
    private val initialTmrWhisperEnabled = labPreferencesStore.isTmrWhisperEnabled()
    private val initialTmrDeckArmed = labPreferencesStore.isTmrDeckArmed()

    private val _uiState = MutableStateFlow(
        AdaptiveSleepUiState(
            selectedHrvProtocol = initialProtocol,
            personalResonanceBpm = initialResonanceBpm,
            hapticBreathPacerEnabled = initialHapticEnabled,
            remShieldEnabled = initialRemShieldEnabled,
            tmrWhisperEnabled = initialTmrWhisperEnabled,
            isTmrDeckArmed = initialTmrDeckArmed
        )
    )
    val uiState: StateFlow<AdaptiveSleepUiState> = _uiState.asStateFlow()

    private val _trendsTimeframe = MutableStateFlow(TrendsTimeframe.SEVEN_DAYS)
    private val _trendsModeFilter = MutableStateFlow(TrendsModeFilter.ALL)
    private val _trendsCleanNightsOnly = MutableStateFlow(false)

    private val _calibrationState = MutableStateFlow(
        CalibrationPreviewState(testBpm = initialResonanceBpm)
    )
    private val _preSleepDrillState = MutableStateFlow(PreSleepDrillState())
    private val _dormioState = MutableStateFlow(DormioNapUiState())
    private val _morningCheckState = MutableStateFlow(MorningCheckUiState())

    val trendsState: StateFlow<TrendsUiState> = combine(
        sleepSessionRepository.allSessions,
        cognitiveLabRepository.allCognitiveChecks,
        cognitiveLabRepository.allInsights,
        combine(_trendsTimeframe, _trendsModeFilter, _trendsCleanNightsOnly) { tf, mf, clean ->
            Triple(tf, mf, clean)
        }
    ) { allSessions, allChecks, allInsights, filters ->
        val (timeframe, modeFilter, cleanNightsOnly) = filters
        val nowMillis = System.currentTimeMillis()
        val timeFiltered = if (timeframe.days != null) {
            val cutoff = nowMillis - TimeUnit.DAYS.toMillis(timeframe.days.toLong())
            allSessions.filter { it.endTimeMillis >= cutoff }
        } else {
            allSessions
        }

        val cleanAdjusted = if (cleanNightsOnly) {
            timeFiltered.filter { it.confounderTags.isBlank() }
        } else {
            timeFiltered
        }

        val hrvBoostSessions = cleanAdjusted.filter { it.therapyMode == SleepTherapyMode.HRV_BOOST.name }
        val adaptiveSessions = cleanAdjusted.filter { it.therapyMode == SleepTherapyMode.ADAPTIVE.name }

        val hrvBoostAvg = hrvBoostSessions.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()
        val adaptiveAvg = adaptiveSessions.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()
        val boostDelta = if (hrvBoostAvg != null && adaptiveAvg != null) hrvBoostAvg - adaptiveAvg else null

        val filtered = when (modeFilter) {
            TrendsModeFilter.ALL -> cleanAdjusted
            TrendsModeFilter.HRV_BOOST -> hrvBoostSessions
            TrendsModeFilter.ADAPTIVE -> adaptiveSessions
        }

        val avgHrv = if (filtered.isNotEmpty()) filtered.map { it.avgHrvRmssd }.average() else 0.0
        val avgDuration = if (filtered.isNotEmpty()) filtered.map { it.durationSeconds }.average().toLong() else 0L
        val avgDeep = if (filtered.isNotEmpty()) filtered.map { it.deepSleepPercent }.average().toInt() else 0

        val leaderboard = computeProtocolLeaderboard(timeFiltered)
        val cognitiveImpact = CognitiveLabEngine.computeCognitiveImpactSummary(
            sessions = timeFiltered,
            checks = allChecks,
            insights = allInsights
        )

        TrendsUiState(
            timeframe = timeframe,
            modeFilter = modeFilter,
            cleanNightsOnly = cleanNightsOnly,
            sessions = filtered,
            totalStoredSessions = allSessions.size,
            avgHrvRmssd = avgHrv,
            avgDurationSeconds = avgDuration,
            avgDeepSleepPercent = avgDeep,
            hrvBoostAvgRmssd = hrvBoostAvg,
            adaptiveAvgRmssd = adaptiveAvg,
            hrvBoostDeltaMs = boostDelta,
            protocolLeaderboard = leaderboard,
            cognitiveImpact = cognitiveImpact
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TrendsUiState()
    )

    val labState: StateFlow<SleepLabUiState> = combine(
        sleepLabRepository.allExperiments,
        sleepSessionRepository.allSessions,
        _calibrationState,
        _uiState
    ) { experiments, allSessions, calibration, ui ->
        val activeExp = experiments.firstOrNull { it.isActive }
        val activeStats = activeExp?.let { computeExperimentStats(it, allSessions) }
        val pastStats = experiments
            .filter { !it.isActive }
            .map { computeExperimentStats(it, allSessions) }

        SleepLabUiState(
            personalResonanceBpm = ui.personalResonanceBpm,
            hapticBreathPacerEnabled = ui.hapticBreathPacerEnabled,
            isCalibrationPreviewActive = calibration.isActive,
            calibrationTestBpm = calibration.testBpm,
            calibrationElapsedSeconds = calibration.elapsedSeconds,
            calibrationBreathEnvelope = calibration.breathEnvelope,
            calibrationIsInhaling = calibration.isInhaling,
            activeExperiment = activeExp,
            activeExperimentStats = activeStats,
            pastExperiments = pastStats,
            protocolLeaderboard = computeProtocolLeaderboard(allSessions)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SleepLabUiState(
            personalResonanceBpm = initialResonanceBpm,
            hapticBreathPacerEnabled = initialHapticEnabled,
            calibrationTestBpm = initialResonanceBpm
        )
    )

    val cognitiveState: StateFlow<CognitiveLabUiState> = combine(
        cognitiveLabRepository.allTmrCards,
        cognitiveLabRepository.allInsights,
        cognitiveLabRepository.allCognitiveChecks,
        sleepSessionRepository.allSessions,
        combine(_uiState, _preSleepDrillState, _dormioState, _morningCheckState) { ui, drill, dormio, check ->
            listOf(ui, drill, dormio, check)
        }
    ) { cards, insights, checks, sessions, packed ->
        val ui = packed[0] as AdaptiveSleepUiState
        val drill = packed[1] as PreSleepDrillState
        val dormio = packed[2] as DormioNapUiState
        val check = packed[3] as MorningCheckUiState
        val impact = CognitiveLabEngine.computeCognitiveImpactSummary(sessions, checks, insights)

        CognitiveLabUiState(
            tmrCards = cards,
            isDeckArmed = ui.isTmrDeckArmed,
            tmrWhisperEnabled = ui.tmrWhisperEnabled,
            isPreSleepDrillActive = drill.isActive,
            drillCardIndex = drill.cardIndex,
            isDrillAnswerVisible = drill.isAnswerVisible,
            dormioState = dormio,
            hypnagogicInsights = insights,
            morningCheck = check,
            recentChecks = checks.take(10),
            impactSummary = impact
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CognitiveLabUiState(
            isDeckArmed = initialTmrDeckArmed,
            tmrWhisperEnabled = initialTmrWhisperEnabled
        )
    )

    private var sessionTimerJob: Job? = null
    private var mappingLoopJob: Job? = null
    private var telemetrySyncJob: Job? = null
    private var hapticPulseJob: Job? = null
    private var calibrationTimerJob: Job? = null
    private var dormioNapJob: Job? = null
    private var fluidSprintJob: Job? = null

    private var sessionStartTimeMillis: Long = 0L
    private var sessionStartHrBpm: Int = 68
    private var activeSessionExperimentId: Long? = null
    private var activeSessionExperimentArm: String? = null
    private var latestActiveExperimentStats: ExperimentStats? = null
    private var lastObservedBreathInhaling: Boolean? = null

    // Tandem SWA + TMR overnight cue tracking
    private var latestArmedCuedCards: List<TmrCardEntity> = emptyList()
    private var latestAllTmrCards: List<TmrCardEntity> = emptyList()
    private var tmrCursorIndex: Int = 0
    private var lastTmrCueTimestampMillis: Long = 0L

    // 3x3 Fluid N-Back Sprint internal tracking
    private val fluidCellHistory = mutableListOf<Int>()
    private val fluidReactionTimesMs = mutableListOf<Long>()
    private var fluidCurrentStepShownAtMillis: Long = 0L
    private var fluidCurrentStepIsTarget: Boolean = false

    private val sessionHrHistory = mutableListOf<Int>()
    private val sessionHrvHistory = mutableListOf<Double>()
    private val sessionStagesHistory = mutableListOf<SleepStage>()

    init {
        checkHealthConnectStatus()

        audioOutputRouter.onAudioFocusLostListener = {
            if (_uiState.value.isPlaying) {
                dspSynthesizer.stop()
                _uiState.update { it.copy(isPlaying = false) }
            }
            if (_calibrationState.value.isActive) {
                stopCalibrationPreview()
            }
        }
        audioOutputRouter.onAudioFocusGainedListener = {
            if (_uiState.value.sessionElapsedSeconds > 0) {
                dspSynthesizer.start()
                _uiState.update { it.copy(isPlaying = true) }
            }
        }

        viewModelScope.launch {
            audioOutputRouter.activeTransducer.collect { transducer ->
                _uiState.update { it.copy(activeTransducer = transducer) }
                recalculateAudioParams()
            }
        }

        viewModelScope.launch {
            audioOutputRouter.activeDeviceDescription.collect { desc ->
                _uiState.update { it.copy(activeDeviceDescription = desc) }
            }
        }

        viewModelScope.launch {
            sensorRepository.currentState.collect { vitals ->
                _uiState.update { it.copy(vitals = vitals) }
                if (_uiState.value.isPlaying) {
                    sessionHrHistory.add(vitals.heartRateBpm)
                    sessionHrvHistory.add(vitals.hrvRmssdMillis)
                    sessionStagesHistory.add(vitals.sleepStage)
                }
                recalculateAudioParams()
            }
        }

        // Keep Nightstand synchronized with tonight's scheduled N-of-1 experiment arm
        viewModelScope.launch {
            combine(
                sleepLabRepository.activeExperiment,
                sleepSessionRepository.allSessions
            ) { activeExp, sessions ->
                activeExp?.let { computeExperimentStats(it, sessions) }
            }.collect { stats ->
                latestActiveExperimentStats = stats
                val summaryBanner = stats?.let {
                    val nextNightNum = (it.totalCompletedNights + 1).coerceAtMost(it.totalTargetNights)
                    "N-of-1 Night $nextNightNum/${it.totalTargetNights} • Arm ${it.nextArm}: ${it.nextProtocol.shortLabel}"
                }
                _uiState.update { current ->
                    current.copy(
                        activeExperimentTonightSummary = summaryBanner,
                        selectedHrvProtocol = if (!current.isPlaying && stats != null) {
                            stats.nextProtocol
                        } else {
                            current.selectedHrvProtocol
                        }
                    )
                }
                if (!_uiState.value.isPlaying && stats != null) {
                    recalculateAudioParams()
                }
            }
        }

        // Keep live cache of armed TMR cards for the overnight NREM spindle-gap scheduler
        viewModelScope.launch {
            cognitiveLabRepository.allTmrCards.collect { cards ->
                latestAllTmrCards = cards
                val cuedCards = cards.filter { it.isArmedForTonight && it.assignedToCuedArm }
                latestArmedCuedCards = cuedCards
                _uiState.update { current ->
                    val stillArmed = current.isTmrDeckArmed && cards.any { it.isArmedForTonight }
                    if (current.isTmrDeckArmed && !stillArmed) {
                        labPreferencesStore.setTmrDeckArmed(false)
                    }
                    current.copy(
                        isTmrDeckArmed = stillArmed,
                        tmrArmedCuedCount = cuedCards.size
                    )
                }
            }
        }

        // Periodic Dynamic Mapping and Alarm check loop (runs every second)
        mappingLoopJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (!_calibrationState.value.isActive && _dormioState.value.phase == DormioNapPhase.IDLE) {
                    recalculateAudioParams()
                }
            }
        }

        // Smooth 10 Hz DSP telemetry mirror (breath swell, SWA pulse window, cardiac pulse, TMR shimmer + optional haptic breath tick)
        telemetrySyncJob = viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                val cal = _calibrationState.value
                val isBreathLiveInSession = state.isPlaying &&
                    state.therapyMode == SleepTherapyMode.HRV_BOOST &&
                    state.synthesisParams.breathPacerDepth > 0.05f

                if (cal.isActive) {
                    val inhaling = dspSynthesizer.isBreathInhaling
                    val env = dspSynthesizer.currentBreathEnvelope
                    if (state.hapticBreathPacerEnabled && lastObservedBreathInhaling != null && lastObservedBreathInhaling != inhaling) {
                        triggerGentleBreathHaptic(inhaling)
                    }
                    lastObservedBreathInhaling = inhaling
                    _calibrationState.update {
                        it.copy(breathEnvelope = env, isInhaling = inhaling)
                    }
                    delay(100L)
                } else if (state.isPlaying) {
                    val inhaling = dspSynthesizer.isBreathInhaling
                    if (isBreathLiveInSession && state.hapticBreathPacerEnabled &&
                        lastObservedBreathInhaling != null && lastObservedBreathInhaling != inhaling
                    ) {
                        triggerGentleBreathHaptic(inhaling)
                    }
                    lastObservedBreathInhaling = if (isBreathLiveInSession) inhaling else null

                    _uiState.update {
                        it.copy(
                            breathEnvelope = if (isBreathLiveInSession) dspSynthesizer.currentBreathEnvelope else 0f,
                            isBreathInhaling = inhaling,
                            isSwaPulseWindowActive = dspSynthesizer.isSwaPulseWindowActive,
                            swaPulseEnvelope = dspSynthesizer.currentSwaPulseEnvelope,
                            cardiacPulseEnvelope = dspSynthesizer.currentCardiacPulseEnvelope,
                            tmrMotifEnvelope = dspSynthesizer.currentTmrMotifEnvelope
                        )
                    }
                    delay(100L)
                } else {
                    lastObservedBreathInhaling = null
                    val motifEnv = dspSynthesizer.currentTmrMotifEnvelope
                    if (state.breathEnvelope != 0f || state.swaPulseEnvelope != 0f ||
                        state.cardiacPulseEnvelope != 0f || state.tmrMotifEnvelope != motifEnv
                    ) {
                        _uiState.update {
                            it.copy(
                                breathEnvelope = 0f,
                                isBreathInhaling = true,
                                isSwaPulseWindowActive = false,
                                swaPulseEnvelope = 0f,
                                cardiacPulseEnvelope = 0f,
                                tmrMotifEnvelope = motifEnv
                            )
                        }
                    }
                    delay(250L)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioOutputRouter.release()
        whisperCueController.release()
        if (!_uiState.value.isPlaying) {
            SleepAudioService.stopService(getApplication())
        }
        sessionTimerJob?.cancel()
        mappingLoopJob?.cancel()
        telemetrySyncJob?.cancel()
        hapticPulseJob?.cancel()
        calibrationTimerJob?.cancel()
        dormioNapJob?.cancel()
        fluidSprintJob?.cancel()
        vibrator?.cancel()
    }

    fun checkHealthConnectStatus() {
        viewModelScope.launch {
            val available = healthConnectManager.isSdkAvailable()
            val permissions = if (available) healthConnectManager.hasAllPermissions() else false
            _uiState.update {
                it.copy(
                    isHealthConnectAvailable = available,
                    hasHealthPermissions = permissions,
                    isSimulationMode = false // Strictly default to REAL wearable data
                )
            }
            sensorRepository.setSimulationMode(false)
            if (permissions) {
                sensorRepository.refreshRealDataNow()
            }
        }
    }

    fun refreshRealHealthData() {
        sensorRepository.refreshRealDataNow()
    }

    // --- HRV Boost & Science Protocol Controls ---

    fun setTherapyMode(mode: SleepTherapyMode) {
        if (_uiState.value.therapyMode == mode) return

        _uiState.update { current ->
            if (mode == SleepTherapyMode.HRV_BOOST) {
                dspSynthesizer.resetBreathPhase()
                val recommendedCarrier = if (current.baseCarrierHz == 160.0f) {
                    AdaptiveMappingEngine.HRV_BOOST_DEFAULT_CARRIER_HZ
                } else {
                    current.baseCarrierHz
                }
                val recommendedNoise = if (current.noiseType == NoiseType.OFF) NoiseType.PINK else current.noiseType
                val recommendedNoiseVol = if (current.noiseType == NoiseType.OFF) 0.28f else current.noiseVolume
                val scheduledProtocol = latestActiveExperimentStats?.nextProtocol ?: current.selectedHrvProtocol
                current.copy(
                    therapyMode = mode,
                    selectedHrvProtocol = scheduledProtocol,
                    baseCarrierHz = recommendedCarrier,
                    noiseType = recommendedNoise,
                    noiseVolume = recommendedNoiseVol,
                    hrvWindDownElapsedSeconds = 0L
                )
            } else {
                val restoredCarrier = if (current.baseCarrierHz == AdaptiveMappingEngine.HRV_BOOST_DEFAULT_CARRIER_HZ) {
                    160.0f
                } else {
                    current.baseCarrierHz
                }
                current.copy(
                    therapyMode = mode,
                    baseCarrierHz = restoredCarrier,
                    breathEnvelope = 0.0f
                )
            }
        }
        recalculateAudioParams()
    }

    fun setHrvProtocol(protocol: HrvBoostProtocol) {
        labPreferencesStore.setDefaultHrvProtocol(protocol)
        dspSynthesizer.resetBreathPhase()
        _uiState.update { current ->
            val ensureNoise = if (current.noiseType == NoiseType.OFF) NoiseType.PINK else current.noiseType
            current.copy(
                therapyMode = SleepTherapyMode.HRV_BOOST,
                selectedHrvProtocol = protocol,
                noiseType = ensureNoise,
                hrvWindDownElapsedSeconds = 0L
            )
        }
        recalculateAudioParams()
    }

    fun toggleConfounderTag(tag: BedtimeConfounder) {
        _uiState.update { current ->
            val updated = current.activeConfounderTags.toMutableSet()
            if (!updated.add(tag)) updated.remove(tag)
            current.copy(activeConfounderTags = updated)
        }
    }

    fun clearConfounderTags() {
        _uiState.update { it.copy(activeConfounderTags = emptySet()) }
    }

    fun restartHrvWindDown() {
        dspSynthesizer.resetBreathPhase()
        sessionStartHrBpm = _uiState.value.vitals.heartRateBpm
        _uiState.update {
            it.copy(
                therapyMode = SleepTherapyMode.HRV_BOOST,
                hrvWindDownElapsedSeconds = 0L
            )
        }
        recalculateAudioParams()
    }

    // --- Sleep Lab Calibration & Haptic Breath Pacer ---

    fun setCalibrationTestBpm(bpm: Float) {
        val clamped = bpm.coerceIn(4.5f, 6.5f)
        _calibrationState.update { it.copy(testBpm = clamped) }
        if (_calibrationState.value.isActive) {
            pushCalibrationDspParams(clamped)
        }
    }

    fun savePersonalResonanceBpm(bpm: Float) {
        val clamped = bpm.coerceIn(4.5f, 6.5f)
        labPreferencesStore.setPersonalResonanceBpm(clamped)
        _uiState.update { it.copy(personalResonanceBpm = clamped) }
        _calibrationState.update { it.copy(testBpm = clamped) }
        if (!_calibrationState.value.isActive) {
            recalculateAudioParams()
        }
    }

    fun setHapticBreathPacerEnabled(enabled: Boolean) {
        labPreferencesStore.setHapticBreathPacerEnabled(enabled)
        _uiState.update { it.copy(hapticBreathPacerEnabled = enabled) }
    }

    fun toggleCalibrationPreview() {
        if (_calibrationState.value.isActive) {
            stopCalibrationPreview()
        } else {
            startCalibrationPreview()
        }
    }

    private fun startCalibrationPreview() {
        // Don't interrupt an active overnight sleep session
        if (_uiState.value.isPlaying) return
        val testBpm = _calibrationState.value.testBpm
        audioOutputRouter.requestAudioFocus()
        dspSynthesizer.resetBreathPhase()
        lastObservedBreathInhaling = null
        pushCalibrationDspParams(testBpm)
        dspSynthesizer.start()

        _calibrationState.update {
            it.copy(isActive = true, elapsedSeconds = 0L, breathEnvelope = 0f, isInhaling = true)
        }

        calibrationTimerJob?.cancel()
        calibrationTimerJob = viewModelScope.launch {
            while (isActive && _calibrationState.value.isActive) {
                delay(1000L)
                _calibrationState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
            }
        }
    }

    fun stopCalibrationPreview() {
        if (!_calibrationState.value.isActive) return
        calibrationTimerJob?.cancel()
        dspSynthesizer.stop()
        audioOutputRouter.abandonAudioFocus()
        lastObservedBreathInhaling = null
        _calibrationState.update {
            it.copy(isActive = false, elapsedSeconds = 0L, breathEnvelope = 0f, isInhaling = true)
        }
    }

    private fun pushCalibrationDspParams(bpm: Float) {
        val cycleHz = bpm.coerceIn(4.5f, 6.5f) / 60.0f
        val current = _uiState.value
        val previewParams = AudioSynthesisParams(
            carrierFrequencyHz = AdaptiveMappingEngine.HRV_BOOST_DEFAULT_CARRIER_HZ,
            beatFrequencyHz = 5.5f,
            acousticMode = if (current.activeTransducer == TransducerType.OPEN_SPEAKERS) {
                AcousticMode.ISOCHRONIC
            } else {
                AcousticMode.BINAURAL
            },
            targetBand = BrainwaveBand.THETA,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.42f,
            noiseFilterCutoffHz = 1150.0f,
            masterVolume = current.masterVolume.coerceAtLeast(0.6f),
            isPlaying = true,
            therapyMode = SleepTherapyMode.HRV_BOOST,
            breathPacerDepth = 1.0f,
            breathCycleHz = cycleHz,
            hrvBoostPhase = HrvBoostPhase.RESONANCE_WIND_DOWN,
            hrvProtocol = HrvBoostProtocol.SWA_PINK_PULSES,
            swaPulseEnabled = false,
            swaPulseIntensity = 0.0f,
            cardiacDecelDepth = 0.0f,
            transducerType = current.activeTransducer,
            toneLayerGain = 0.35f
        )
        dspSynthesizer.updateParams(previewParams)
    }

    // --- N-of-1 Personal Experiment Controls ---

    fun startLabExperiment(preset: LabExperimentPreset) {
        viewModelScope.launch {
            sleepLabRepository.startNewExperiment(
                title = preset.title,
                armAProtocol = preset.armA.name,
                armBProtocol = preset.armB.name,
                targetNightsPerArm = preset.targetNightsPerArm
            )
            // Switch smoothly into HRV Boost with Arm A ready for Night 1
            _uiState.update {
                it.copy(
                    therapyMode = SleepTherapyMode.HRV_BOOST,
                    selectedHrvProtocol = preset.armA
                )
            }
            recalculateAudioParams()
        }
    }

    fun completeActiveExperiment() {
        val activeId = latestActiveExperimentStats?.experiment?.id ?: return
        viewModelScope.launch {
            sleepLabRepository.completeExperiment(activeId)
        }
    }

    fun stopActiveExperiment() {
        viewModelScope.launch {
            sleepLabRepository.stopActiveExperiment()
        }
    }

    fun deleteExperiment(experimentId: Long) {
        viewModelScope.launch {
            sleepLabRepository.deleteExperiment(experimentId)
        }
    }

    fun setRemShieldEnabled(enabled: Boolean) {
        labPreferencesStore.setRemShieldEnabled(enabled)
        _uiState.update { it.copy(remShieldEnabled = enabled) }
        recalculateAudioParams()
    }

    // --- Cognitive Sleep Lab: TMR Study Studio & Pre-Sleep Anchor Drill ---

    fun addTmrCard(
        frontPrompt: String,
        backAnswer: String,
        cueWord: String,
        motif: TmrAcousticMotif
    ) {
        if (frontPrompt.isBlank() || backAnswer.isBlank()) return
        viewModelScope.launch {
            cognitiveLabRepository.addTmrCard(frontPrompt, backAnswer, cueWord, motif)
        }
    }

    fun toggleTmrCardArmed(cardId: Long, armed: Boolean) {
        viewModelScope.launch {
            cognitiveLabRepository.toggleCardArmed(cardId, armed)
        }
    }

    fun deleteTmrCard(cardId: Long) {
        viewModelScope.launch {
            cognitiveLabRepository.deleteTmrCard(cardId)
        }
    }

    fun setTmrWhisperEnabled(enabled: Boolean) {
        labPreferencesStore.setTmrWhisperEnabled(enabled)
        _uiState.update { it.copy(tmrWhisperEnabled = enabled) }
    }

    fun previewTmrMotif(motif: TmrAcousticMotif, cueWord: String = "") {
        dspSynthesizer.triggerTmrMotif(motif, gain = 0.36f)
        if (_uiState.value.tmrWhisperEnabled && cueWord.isNotBlank()) {
            viewModelScope.launch {
                delay(420L)
                whisperCueController.speakSoftCue(cueWord, volume = 0.45f)
            }
        }
    }

    fun armTmrDeckForTonight() {
        val currentCards = latestAllTmrCards
        if (currentCards.none { it.isArmedForTonight }) return
        viewModelScope.launch {
            val balanced = cognitiveLabRepository.armDeckWithBalancedSplit(currentCards)
            val cuedCount = balanced.count { it.assignedToCuedArm }
            labPreferencesStore.setTmrDeckArmed(cuedCount > 0)
            tmrCursorIndex = 0
            lastTmrCueTimestampMillis = 0L
            _uiState.update {
                it.copy(
                    isTmrDeckArmed = cuedCount > 0,
                    tmrArmedCuedCount = cuedCount,
                    tmrCuesDeliveredTonight = 0
                )
            }
        }
    }

    fun disarmTmrDeck() {
        labPreferencesStore.setTmrDeckArmed(false)
        _uiState.update { it.copy(isTmrDeckArmed = false) }
    }

    fun startPreSleepDrill() {
        val armedCards = latestAllTmrCards.filter { it.isArmedForTonight }
        if (armedCards.isEmpty()) return
        _preSleepDrillState.value = PreSleepDrillState(isActive = true, cardIndex = 0, isAnswerVisible = false)
        val firstCard = armedCards.first()
        previewTmrMotif(TmrAcousticMotif.fromKey(firstCard.motifKey), firstCard.cueWord)
    }

    fun revealPreSleepDrillAnswer() {
        val armedCards = latestAllTmrCards.filter { it.isArmedForTonight }
        val idx = _preSleepDrillState.value.cardIndex
        _preSleepDrillState.update { it.copy(isAnswerVisible = true) }
        armedCards.getOrNull(idx)?.let { card ->
            previewTmrMotif(TmrAcousticMotif.fromKey(card.motifKey), card.cueWord)
        }
    }

    fun nextPreSleepDrillCard() {
        val armedCards = latestAllTmrCards.filter { it.isArmedForTonight }
        if (armedCards.isEmpty()) {
            closePreSleepDrill()
            return
        }
        val nextIdx = _preSleepDrillState.value.cardIndex + 1
        if (nextIdx >= armedCards.size) {
            closePreSleepDrill()
        } else {
            _preSleepDrillState.value = PreSleepDrillState(isActive = true, cardIndex = nextIdx, isAnswerVisible = false)
            val card = armedCards[nextIdx]
            previewTmrMotif(TmrAcousticMotif.fromKey(card.motifKey), card.cueWord)
        }
    }

    fun closePreSleepDrill() {
        whisperCueController.stop()
        _preSleepDrillState.value = PreSleepDrillState(isActive = false, cardIndex = 0, isAnswerVisible = false)
    }

    // --- Cognitive Sleep Lab: MIT "Dormio" N1 Hypnagogic Creative Nap Incubator ---

    fun updateDormioPrompt(prompt: String) {
        _dormioState.update { it.copy(problemPrompt = prompt) }
    }

    fun updateDormioConfig(driftMinutes: Int? = null, holdMinutes: Int? = null, cycles: Int? = null) {
        _dormioState.update { current ->
            current.copy(
                driftWindowMinutes = (driftMinutes ?: current.driftWindowMinutes).coerceIn(4, 15),
                incubationHoldMinutes = (holdMinutes ?: current.incubationHoldMinutes).coerceIn(2, 8),
                targetCycles = (cycles ?: current.targetCycles).coerceIn(1, 3)
            )
        }
    }

    fun startDormioNap() {
        if (_uiState.value.isPlaying) return // Don't conflict with overnight session
        if (_calibrationState.value.isActive) stopCalibrationPreview()

        val prompt = _dormioState.value.problemPrompt.trim()
            .ifBlank { "Creative solution & unexpected connections" }
        val startHr = _uiState.value.vitals.heartRateBpm

        audioOutputRouter.requestAudioFocus()
        dspSynthesizer.resetBreathPhase()
        pushDormioOnsetDspParams()
        dspSynthesizer.start()

        _dormioState.update {
            it.copy(
                problemPrompt = prompt,
                currentCycle = 1,
                phase = DormioNapPhase.DRIFTING,
                elapsedSeconds = 0L,
                phaseElapsedSeconds = 0L,
                napStartHrBpm = startHr,
                n1TriggerReason = ""
            )
        }

        // Gentle opening prompt whisper to seed waking intention
        whisperCueController.speakSoftCue("Remember to think of $prompt", volume = 0.36f)
        launchDormioStateMachine()
    }

    /**
     * Allows immediate transition from Drifting into Stage N1 Incubation (useful if the user
     * feels drowsy early or wants to experience the Dormio cycle right away).
     */
    fun triggerDormioN1Early() {
        val current = _dormioState.value
        if (current.phase != DormioNapPhase.DRIFTING) return
        enterDormioIncubationPhase("Manual N1 twilight trigger")
    }

    fun triggerDormioWakeCaptureNow() {
        val current = _dormioState.value
        if (current.phase != DormioNapPhase.INCUBATING_N1 && current.phase != DormioNapPhase.DRIFTING) return
        enterDormioCapturePhase()
    }

    private fun launchDormioStateMachine() {
        dormioNapJob?.cancel()
        dormioNapJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val d = _dormioState.value
                if (d.phase == DormioNapPhase.IDLE || d.phase == DormioNapPhase.CAPTURING_INSIGHT) {
                    break
                }

                val nextElapsed = d.elapsedSeconds + 1L
                val nextPhaseElapsed = d.phaseElapsedSeconds + 1L
                _dormioState.update {
                    it.copy(elapsedSeconds = nextElapsed, phaseElapsedSeconds = nextPhaseElapsed)
                }

                when (d.phase) {
                    DormioNapPhase.DRIFTING -> {
                        val liveVitals = _uiState.value.vitals
                        val hrDropped = nextPhaseElapsed >= 45L && (d.napStartHrBpm - liveVitals.heartRateBpm) >= 5
                        val stageLight = nextPhaseElapsed >= 45L && liveVitals.sleepStage == SleepStage.LIGHT
                        val driftTimeout = nextPhaseElapsed >= d.driftWindowMinutes * 60L

                        if (hrDropped || stageLight || driftTimeout) {
                            val reason = when {
                                hrDropped -> "Detected HR deceleration (-${d.napStartHrBpm - liveVitals.heartRateBpm} bpm)"
                                stageLight -> "Detected Stage N1/Light onset"
                                else -> "Calibrated ${d.driftWindowMinutes}m drift window reached"
                            }
                            enterDormioIncubationPhase(reason)
                        }
                    }
                    DormioNapPhase.INCUBATING_N1 -> {
                        if (nextPhaseElapsed >= d.incubationHoldMinutes * 60L) {
                            enterDormioCapturePhase()
                        }
                    }
                    else -> break
                }
            }
        }
    }

    private fun enterDormioIncubationPhase(reason: String) {
        val prompt = _dormioState.value.problemPrompt
        _dormioState.update {
            it.copy(
                phase = DormioNapPhase.INCUBATING_N1,
                phaseElapsedSeconds = 0L,
                n1TriggerReason = reason
            )
        }
        // Subtle harmonic motif + ultra-soft N1 prompt whisper without startling the sleeper
        dspSynthesizer.triggerTmrMotif(TmrAcousticMotif.SUB_BELL_HUM, gain = 0.20f)
        viewModelScope.launch {
            delay(500L)
            whisperCueController.speakSoftCue("Think of $prompt", volume = 0.24f)
        }
    }

    private fun enterDormioCapturePhase() {
        dormioNapJob?.cancel()
        dspSynthesizer.stop()
        dspSynthesizer.triggerDormioWakeChime()
        triggerGentleBreathHaptic(inhaling = true)
        _dormioState.update {
            it.copy(
                phase = DormioNapPhase.CAPTURING_INSIGHT,
                phaseElapsedSeconds = 0L
            )
        }
    }

    fun saveDormioInsight(capturedText: String, continueNextCycle: Boolean) {
        val current = _dormioState.value
        val cleaned = capturedText.trim()
        if (cleaned.isNotEmpty()) {
            viewModelScope.launch {
                cognitiveLabRepository.saveHypnagogicInsight(
                    problemPrompt = current.problemPrompt,
                    capturedInsight = cleaned,
                    napDurationSeconds = current.elapsedSeconds.coerceAtLeast(1L),
                    cyclesCompleted = current.currentCycle.coerceAtLeast(1)
                )
            }
        }

        if (continueNextCycle && current.currentCycle < current.targetCycles) {
            dspSynthesizer.resetBreathPhase()
            pushDormioOnsetDspParams()
            dspSynthesizer.start()
            _dormioState.update {
                it.copy(
                    currentCycle = it.currentCycle + 1,
                    phase = DormioNapPhase.DRIFTING,
                    phaseElapsedSeconds = 0L,
                    napStartHrBpm = _uiState.value.vitals.heartRateBpm,
                    n1TriggerReason = ""
                )
            }
            launchDormioStateMachine()
        } else {
            stopDormioNap()
        }
    }

    fun stopDormioNap() {
        dormioNapJob?.cancel()
        whisperCueController.stop()
        if (!_uiState.value.isPlaying) {
            dspSynthesizer.stop()
            audioOutputRouter.abandonAudioFocus()
        }
        _dormioState.update {
            it.copy(
                phase = DormioNapPhase.IDLE,
                currentCycle = 0,
                elapsedSeconds = 0L,
                phaseElapsedSeconds = 0L,
                n1TriggerReason = ""
            )
        }
    }

    fun deleteDormioInsight(id: Long) {
        viewModelScope.launch {
            cognitiveLabRepository.deleteInsight(id)
        }
    }

    private fun pushDormioOnsetDspParams() {
        val current = _uiState.value
        val params = AudioSynthesisParams(
            carrierFrequencyHz = 136.1f,
            beatFrequencyHz = 5.2f, // Gentle hypnagogic Theta
            acousticMode = if (current.activeTransducer == TransducerType.OPEN_SPEAKERS) {
                AcousticMode.ISOCHRONIC
            } else {
                AcousticMode.BINAURAL
            },
            targetBand = BrainwaveBand.THETA,
            noiseType = NoiseType.PINK,
            noiseVolume = 0.24f,
            noiseFilterCutoffHz = 950.0f,
            masterVolume = current.masterVolume.coerceIn(0.45f, 0.80f),
            isPlaying = true,
            therapyMode = SleepTherapyMode.ADAPTIVE,
            breathPacerDepth = 0.45f,
            breathCycleHz = current.personalResonanceBpm / 60.0f,
            transducerType = current.activeTransducer,
            toneLayerGain = 0.35f,
            remShieldEnabled = false,
            remShieldState = RemShieldState.ONSET_MASKING
        )
        dspSynthesizer.updateParams(params)
    }

    // --- Cognitive Sleep Lab: 60-Second Morning Recall & 3x3 Fluid Sprint Check ---

    fun setFluidNBackLevel(level: Int) {
        val clamped = level.coerceIn(1, 2)
        _morningCheckState.update { it.copy(nBackLevel = clamped) }
    }

    fun startMorningCheck(includeBlindRecall: Boolean = true) {
        fluidSprintJob?.cancel()
        val armed = latestAllTmrCards.filter { it.isArmedForTonight }.shuffled()
        val nBack = _morningCheckState.value.nBackLevel

        if (includeBlindRecall && armed.isNotEmpty()) {
            _morningCheckState.value = MorningCheckUiState(
                step = MorningCheckStep.BLIND_RECALL,
                recallQueue = armed,
                currentCardIndex = 0,
                isAnswerRevealed = false,
                nBackLevel = nBack
            )
        } else {
            _morningCheckState.value = MorningCheckUiState(
                step = MorningCheckStep.FLUID_SPRINT,
                nBackLevel = nBack,
                sprintSecondsRemaining = 30
            )
            launchFluidSprintLoop()
        }
    }

    fun revealMorningRecallAnswer() {
        _morningCheckState.update { it.copy(isAnswerRevealed = true) }
    }

    fun gradeMorningRecallCard(recalled: Boolean) {
        val state = _morningCheckState.value
        val card = state.recallQueue.getOrNull(state.currentCardIndex) ?: return

        viewModelScope.launch {
            cognitiveLabRepository.saveRecallResult(card.id, recalled)
        }

        val nextCuedTotal = state.cuedTotal + if (card.assignedToCuedArm) 1 else 0
        val nextCuedRecalled = state.cuedRecalled + if (card.assignedToCuedArm && recalled) 1 else 0
        val nextUncuedTotal = state.uncuedTotal + if (!card.assignedToCuedArm) 1 else 0
        val nextUncuedRecalled = state.uncuedRecalled + if (!card.assignedToCuedArm && recalled) 1 else 0
        val nextIdx = state.currentCardIndex + 1

        if (nextIdx < state.recallQueue.size) {
            _morningCheckState.update {
                it.copy(
                    currentCardIndex = nextIdx,
                    isAnswerRevealed = false,
                    cuedRecalled = nextCuedRecalled,
                    cuedTotal = nextCuedTotal,
                    uncuedRecalled = nextUncuedRecalled,
                    uncuedTotal = nextUncuedTotal
                )
            }
        } else {
            // Transition smoothly into Part 2: 30-second Fluid Working-Memory Sprint
            _morningCheckState.update {
                it.copy(
                    step = MorningCheckStep.FLUID_SPRINT,
                    isAnswerRevealed = false,
                    cuedRecalled = nextCuedRecalled,
                    cuedTotal = nextCuedTotal,
                    uncuedRecalled = nextUncuedRecalled,
                    uncuedTotal = nextUncuedTotal,
                    sprintSecondsRemaining = 30
                )
            }
            launchFluidSprintLoop()
        }
    }

    private fun launchFluidSprintLoop() {
        fluidSprintJob?.cancel()
        fluidCellHistory.clear()
        fluidReactionTimesMs.clear()
        fluidCurrentStepIsTarget = false

        val nBack = _morningCheckState.value.nBackLevel
        fluidSprintJob = viewModelScope.launch {
            val totalDurationMs = 30_000L
            val stepIntervalMs = 1_850L
            val startMillis = System.currentTimeMillis()
            var nextStepAt = startMillis

            while (isActive) {
                val now = System.currentTimeMillis()
                val elapsed = now - startMillis
                val remainingSec = ((totalDurationMs - elapsed + 999L) / 1000L).toInt().coerceAtLeast(0)

                if (elapsed >= totalDurationMs) {
                    finalizeMorningCheck()
                    break
                }

                if (now >= nextStepAt) {
                    val nextCell = CognitiveLabEngine.generateNextFluidGridCell(fluidCellHistory, nBack)
                    val isTarget = fluidCellHistory.size >= nBack &&
                        fluidCellHistory[fluidCellHistory.size - nBack] == nextCell
                    fluidCellHistory.add(nextCell)
                    fluidCurrentStepIsTarget = isTarget
                    fluidCurrentStepShownAtMillis = now
                    nextStepAt = now + stepIntervalMs

                    _morningCheckState.update { cur ->
                        cur.copy(
                            sprintSecondsRemaining = remainingSec,
                            activeCellIndex = nextCell,
                            stepCount = cur.stepCount + 1,
                            canRespondToCurrentStep = fluidCellHistory.size > nBack,
                            alreadyRespondedThisStep = false,
                            lastTapFeedback = "",
                            totalTargets = cur.totalTargets + if (isTarget) 1 else 0
                        )
                    }
                } else {
                    _morningCheckState.update { it.copy(sprintSecondsRemaining = remainingSec) }
                }

                delay(150L)
            }
        }
    }

    fun tapFluidSprintMatch() {
        val state = _morningCheckState.value
        if (state.step != MorningCheckStep.FLUID_SPRINT || !state.canRespondToCurrentStep || state.alreadyRespondedThisStep) {
            return
        }
        val reactionMs = (System.currentTimeMillis() - fluidCurrentStepShownAtMillis).coerceIn(120L, 1850L)
        if (fluidCurrentStepIsTarget) {
            fluidReactionTimesMs.add(reactionMs)
            val avgRt = fluidReactionTimesMs.average().toInt()
            _morningCheckState.update {
                it.copy(
                    alreadyRespondedThisStep = true,
                    correctMatches = it.correctMatches + 1,
                    avgReactionMs = avgRt,
                    lastTapFeedback = "HIT"
                )
            }
        } else {
            _morningCheckState.update {
                it.copy(
                    alreadyRespondedThisStep = true,
                    falseAlarms = it.falseAlarms + 1,
                    lastTapFeedback = "FALSE_ALARM"
                )
            }
        }
    }

    private fun finalizeMorningCheck() {
        fluidSprintJob?.cancel()
        val state = _morningCheckState.value
        val avgRt = if (fluidReactionTimesMs.isNotEmpty()) fluidReactionTimesMs.average().toInt() else 0
        val (accuracyPct, readinessScore) = CognitiveLabEngine.computeFluidReadinessScore(
            correctMatches = state.correctMatches,
            totalTargets = state.totalTargets,
            falseAlarms = state.falseAlarms,
            avgReactionMs = avgRt,
            nBackLevel = state.nBackLevel
        )

        val entity = CognitiveCheckEntity(
            timestampMillis = System.currentTimeMillis(),
            cuedRecalled = state.cuedRecalled,
            cuedTotal = state.cuedTotal,
            uncuedRecalled = state.uncuedRecalled,
            uncuedTotal = state.uncuedTotal,
            fluidAccuracyPercent = accuracyPct,
            avgReactionMs = avgRt,
            fluidReadinessScore = readinessScore,
            linkedSessionId = null
        )

        _morningCheckState.update {
            it.copy(
                step = MorningCheckStep.RESULTS,
                sprintSecondsRemaining = 0,
                activeCellIndex = -1,
                avgReactionMs = avgRt,
                latestResult = entity
            )
        }

        viewModelScope.launch {
            cognitiveLabRepository.saveCognitiveCheck(entity)
        }
    }

    fun dismissMorningCheck() {
        fluidSprintJob?.cancel()
        val nBack = _morningCheckState.value.nBackLevel
        _morningCheckState.value = MorningCheckUiState(step = MorningCheckStep.IDLE, nBackLevel = nBack)
    }

    // --- Master Playback Control ---

    fun togglePlayback() {
        if (_calibrationState.value.isActive) {
            stopCalibrationPreview()
        }
        if (_dormioState.value.phase != DormioNapPhase.IDLE) {
            stopDormioNap()
        }

        val nextPlaying = !_uiState.value.isPlaying

        if (nextPlaying) {
            // If an N-of-1 experiment is active and user is in HRV Boost, lock tonight's arm
            val activeStats = latestActiveExperimentStats
            if (activeStats != null && _uiState.value.therapyMode == SleepTherapyMode.HRV_BOOST) {
                activeSessionExperimentId = activeStats.experiment.id
                activeSessionExperimentArm = activeStats.nextArm
                _uiState.update { it.copy(selectedHrvProtocol = activeStats.nextProtocol) }
            } else {
                activeSessionExperimentId = null
                activeSessionExperimentArm = null
            }

            audioOutputRouter.requestAudioFocus()
            dspSynthesizer.resetBreathPhase()
            SleepAudioService.startService(getApplication())
            sessionStartTimeMillis = System.currentTimeMillis()
            lastTmrCueTimestampMillis = 0L
            tmrCursorIndex = 0
            sessionHrHistory.clear()
            sessionHrvHistory.clear()
            sessionStagesHistory.clear()

            val initialVitals = _uiState.value.vitals
            sessionStartHrBpm = initialVitals.heartRateBpm
            sessionHrHistory.add(initialVitals.heartRateBpm)
            sessionHrvHistory.add(initialVitals.hrvRmssdMillis)
            sessionStagesHistory.add(initialVitals.sleepStage)

            _uiState.update {
                it.copy(
                    isPlaying = true,
                    sessionElapsedSeconds = 0L,
                    hrvWindDownElapsedSeconds = 0L,
                    remShieldProtectedSeconds = 0L,
                    tmrCuesDeliveredTonight = 0
                )
            }
            startSessionTimer()
        } else {
            val elapsed = _uiState.value.sessionElapsedSeconds
            audioOutputRouter.abandonAudioFocus()
            whisperCueController.stop()
            SleepAudioService.stopService(getApplication())
            sessionTimerJob?.cancel()
            _uiState.update { it.copy(isPlaying = false) }

            if (elapsed >= 3) {
                generateAndPersistSessionSummary("Manual Sleep Session Completion")
            }
        }
        recalculateAudioParams()
    }

    fun setBaseCarrier(carrierHz: Float) {
        _uiState.update { it.copy(baseCarrierHz = carrierHz) }
        recalculateAudioParams()
    }

    fun setNoiseType(type: NoiseType) {
        _uiState.update { it.copy(noiseType = type) }
        recalculateAudioParams()
    }

    fun setNoiseVolume(vol: Float) {
        _uiState.update { it.copy(noiseVolume = vol.coerceIn(0f, 1f)) }
        recalculateAudioParams()
    }

    fun setNoiseFilterCutoff(cutoffHz: Float) {
        _uiState.update { it.copy(noiseFilterCutoffHz = cutoffHz) }
        recalculateAudioParams()
    }

    fun setMasterVolume(vol: Float) {
        _uiState.update { it.copy(masterVolume = vol.coerceIn(0f, 1f)) }
        recalculateAudioParams()
    }

    fun setAcousticModeOverride(mode: AcousticMode?) {
        _uiState.update { it.copy(manualModeOverride = mode) }
        recalculateAudioParams()
    }

    fun setSleepTimer(minutes: Int) {
        _uiState.update { it.copy(sleepTimerMinutes = minutes) }
    }

    fun toggleDimmedMode() {
        _uiState.update { it.copy(isDimmedMode = !it.isDimmedMode) }
    }

    fun setSimulationMode(enabled: Boolean) {
        _uiState.update { it.copy(isSimulationMode = enabled) }
        sensorRepository.setSimulationMode(enabled)
    }

    fun simulateStage(stage: SleepStage) {
        sensorRepository.simulateStage(stage)
    }

    fun simulateSpike() {
        sensorRepository.simulateArousalSpike()
    }

    // --- Trends Filters & Persistence Actions ---

    fun setTrendsTimeframe(timeframe: TrendsTimeframe) {
        _trendsTimeframe.value = timeframe
    }

    fun setTrendsModeFilter(filter: TrendsModeFilter) {
        _trendsModeFilter.value = filter
    }

    fun setTrendsCleanNightsOnly(cleanOnly: Boolean) {
        _trendsCleanNightsOnly.value = cleanOnly
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            sleepSessionRepository.deleteSession(sessionId)
        }
    }

    // --- Smart Alarm Management ---

    fun updateSmartAlarmConfig(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ) {
        _uiState.update {
            it.copy(
                smartAlarmConfig = it.smartAlarmConfig.copy(
                    isEnabled = enabled,
                    windowStartHour = startHour,
                    windowStartMinute = startMinute,
                    windowEndHour = endHour,
                    windowEndMinute = endMinute,
                    isAlarmRinging = false
                )
            )
        }
        recalculateAudioParams()
    }

    fun dismissAlarm() {
        stopHapticAlarm()
        val triggerReason = _uiState.value.smartAlarmConfig.alarmTriggerReason
        _uiState.update {
            it.copy(
                smartAlarmConfig = it.smartAlarmConfig.copy(
                    isAlarmRinging = false,
                    alarmTriggerReason = ""
                )
            )
        }
        dspSynthesizer.isAlarmChiming = false
        recalculateAudioParams()

        generateAndPersistSessionSummary(triggerReason.ifBlank { "Gentle Smart Alarm Wake-Up" })
    }

    fun snoozeAlarm(minutes: Int = 9) {
        stopHapticAlarm()
        val now = LocalTime.now().plusMinutes(minutes.toLong())
        _uiState.update {
            it.copy(
                smartAlarmConfig = it.smartAlarmConfig.copy(
                    isEnabled = true,
                    windowStartHour = now.hour,
                    windowStartMinute = now.minute,
                    windowEndHour = now.plusMinutes(5).hour,
                    windowEndMinute = now.plusMinutes(5).minute,
                    isAlarmRinging = false,
                    alarmTriggerReason = ""
                )
            )
        }
        dspSynthesizer.isAlarmChiming = false
        recalculateAudioParams()
    }

    fun testAlarmNow() {
        if (_calibrationState.value.isActive) stopCalibrationPreview()
        _uiState.update {
            it.copy(
                smartAlarmConfig = it.smartAlarmConfig.copy(
                    isEnabled = true,
                    isAlarmRinging = true,
                    alarmTriggerReason = "Test Demonstration: Light sleep phase simulation triggered gentle morning awakening."
                )
            )
        }
        if (!_uiState.value.isPlaying) {
            audioOutputRouter.requestAudioFocus()
            SleepAudioService.startService(getApplication())
            sessionStartTimeMillis = System.currentTimeMillis()
            _uiState.update { it.copy(isPlaying = true) }
        }
        startHapticAlarm()
        recalculateAudioParams()
    }

    fun dismissSummary() {
        _uiState.update { it.copy(sessionSummary = null) }
    }

    private fun triggerGentleBreathHaptic(inhaling: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (inhaling) {
                    // Single whisper-soft rise tick at inhale start
                    vibrator?.vibrate(VibrationEffect.createOneShot(24, 38))
                } else {
                    // Subtle soft double-tick signaling extended exhale
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0, 16, 70, 16),
                            intArrayOf(0, 28, 0, 22),
                            -1
                        )
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(if (inhaling) 22 else 14)
            }
        } catch (_: Exception) {
            // Safe ignore on devices without vibration motor or amplitude control
        }
    }

    private fun startHapticAlarm() {
        hapticPulseJob?.cancel()
        hapticPulseJob = viewModelScope.launch {
            while (isActive && _uiState.value.smartAlarmConfig.isAlarmRinging) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(200)
                    }
                } catch (_: Exception) {
                    // Ignore vibration errors
                }
                delay(1200L)
            }
        }
    }

    private fun stopHapticAlarm() {
        hapticPulseJob?.cancel()
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun generateAndPersistSessionSummary(wakeReason: String) {
        val currentState = _uiState.value
        val elapsed = currentState.sessionElapsedSeconds.coerceAtLeast(1L)
        val endTime = System.currentTimeMillis()
        val startTime = if (sessionStartTimeMillis > 0L) sessionStartTimeMillis else endTime - (elapsed * 1000L)

        val avgHr = if (sessionHrHistory.isNotEmpty()) {
            sessionHrHistory.average().toInt()
        } else {
            currentState.vitals.heartRateBpm
        }
        val minHr = if (sessionHrHistory.isNotEmpty()) {
            sessionHrHistory.minOrNull() ?: currentState.vitals.heartRateBpm
        } else {
            currentState.vitals.heartRateBpm
        }
        val avgHrv = if (sessionHrvHistory.isNotEmpty()) {
            sessionHrvHistory.average()
        } else {
            currentState.vitals.hrvRmssdMillis
        }
        val peakHrv = if (sessionHrvHistory.isNotEmpty()) {
            sessionHrvHistory.maxOrNull() ?: avgHrv
        } else {
            avgHrv
        }

        val knownStages = sessionStagesHistory.filter { it != SleepStage.UNKNOWN }
        val (deepPct, lightPct, remPct, awakePct) = if (knownStages.isNotEmpty()) {
            val total = knownStages.size
            val deep = (knownStages.count { it == SleepStage.DEEP } * 100) / total
            val rem = (knownStages.count { it == SleepStage.REM } * 100) / total
            val awake = (knownStages.count { it == SleepStage.AWAKE } * 100) / total
            val light = (100 - deep - rem - awake).coerceAtLeast(0)
            listOf(deep, light, rem, awake)
        } else {
            when (currentState.vitals.sleepStage) {
                SleepStage.DEEP -> listOf(42, 38, 18, 2)
                SleepStage.REM -> listOf(22, 46, 28, 4)
                SleepStage.AWAKE -> listOf(12, 52, 16, 20)
                else -> listOf(28, 50, 18, 4)
            }
        }

        val protocolKey = if (currentState.therapyMode == SleepTherapyMode.HRV_BOOST) {
            currentState.selectedHrvProtocol.name
        } else {
            ""
        }
        val protocolLabel = if (currentState.therapyMode == SleepTherapyMode.HRV_BOOST) {
            currentState.selectedHrvProtocol.displayName
        } else {
            null
        }
        val encodedConfounders = BedtimeConfounder.encodeSet(currentState.activeConfounderTags)
        val expId = activeSessionExperimentId
        val expArm = activeSessionExperimentArm

        val summary = SleepSessionSummary(
            durationSeconds = elapsed,
            avgHeartRate = avgHr,
            minHeartRate = minHr,
            avgHrvRmssd = avgHrv,
            peakHrvRmssd = peakHrv,
            deepSleepPercent = deepPct,
            lightSleepPercent = lightPct,
            remSleepPercent = remPct,
            awakePercent = awakePct,
            wakeUpTrigger = wakeReason,
            therapyMode = currentState.therapyMode,
            protocolLabel = protocolLabel,
            transducerLabel = currentState.activeTransducer.displayName,
            experimentArmLabel = expArm?.let { "N-of-1 Lab • Arm $it Logged" },
            remShieldProtectedSeconds = currentState.remShieldProtectedSeconds,
            tmrCuesDelivered = currentState.tmrCuesDeliveredTonight,
            savedToHistory = true
        )
        _uiState.update {
            it.copy(
                sessionSummary = summary,
                activeConfounderTags = emptySet() // Reset optional bedtime tags for the next night
            )
        }

        val entity = SleepSessionEntity(
            startTimeMillis = startTime,
            endTimeMillis = endTime,
            durationSeconds = elapsed,
            avgHeartRateBpm = avgHr,
            minHeartRateBpm = minHr,
            avgHrvRmssd = avgHrv,
            peakHrvRmssd = peakHrv,
            deepSleepPercent = deepPct,
            lightSleepPercent = lightPct,
            remSleepPercent = remPct,
            awakePercent = awakePct,
            therapyMode = currentState.therapyMode.name,
            wakeUpTrigger = wakeReason,
            hrvProtocol = protocolKey,
            outputTransducer = currentState.activeTransducer.name,
            resonanceBpm = currentState.personalResonanceBpm,
            confounderTags = encodedConfounders,
            experimentId = expId,
            experimentArm = expArm,
            remShieldEnabled = currentState.remShieldEnabled,
            remShieldProtectedSeconds = currentState.remShieldProtectedSeconds,
            tmrCuesDelivered = currentState.tmrCuesDeliveredTonight
        )

        activeSessionExperimentId = null
        activeSessionExperimentArm = null

        viewModelScope.launch {
            sleepSessionRepository.saveSession(entity)
            // Auto-complete experiment when both arms reach their target night count
            val stats = latestActiveExperimentStats
            if (stats != null && expId == stats.experiment.id && expArm != null) {
                val nextACount = stats.armACount + if (expArm == "A") 1 else 0
                val nextBCount = stats.armBCount + if (expArm == "B") 1 else 0
                if (nextACount >= stats.experiment.targetNightsPerArm &&
                    nextBCount >= stats.experiment.targetNightsPerArm
                ) {
                    sleepLabRepository.completeExperiment(expId)
                }
            }
        }
    }

    private fun recalculateAudioParams() {
        val current = _uiState.value
        val effectiveAcousticMode = current.manualModeOverride
            ?: audioOutputRouter.recommendedAcousticMode.value

        val (newParams, updatedAlarm) = mappingEngine.evaluate(
            vitals = current.vitals,
            baseCarrierHz = current.baseCarrierHz,
            activeAcousticMode = effectiveAcousticMode,
            noiseType = current.noiseType,
            noiseVolume = current.noiseVolume,
            noiseFilterCutoff = current.noiseFilterCutoffHz,
            masterVolume = current.masterVolume,
            isPlaying = current.isPlaying,
            smartAlarmConfig = current.smartAlarmConfig,
            therapyMode = current.therapyMode,
            hrvWindDownElapsedSeconds = current.hrvWindDownElapsedSeconds,
            hrvProtocol = current.selectedHrvProtocol,
            personalResonanceBpm = current.personalResonanceBpm,
            transducerType = current.activeTransducer,
            sessionStartHrBpm = sessionStartHrBpm,
            remShieldEnabled = current.remShieldEnabled,
            sessionElapsedSeconds = current.sessionElapsedSeconds
        )

        if (updatedAlarm.isAlarmRinging && !current.smartAlarmConfig.isAlarmRinging) {
            startHapticAlarm()
        }

        dspSynthesizer.isAlarmChiming = updatedAlarm.isAlarmRinging
        if (!_calibrationState.value.isActive && _dormioState.value.phase == DormioNapPhase.IDLE) {
            dspSynthesizer.updateParams(newParams)
        }

        _uiState.update {
            it.copy(
                synthesisParams = newParams,
                smartAlarmConfig = updatedAlarm
            )
        }
    }

    private fun startSessionTimer() {
        sessionTimerJob?.cancel()
        sessionTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value
                val newElapsed = current.sessionElapsedSeconds + 1
                val newWindDownElapsed = if (current.therapyMode == SleepTherapyMode.HRV_BOOST) {
                    current.hrvWindDownElapsedSeconds + 1
                } else {
                    current.hrvWindDownElapsedSeconds
                }
                val newRemProtected = if (current.synthesisParams.remShieldState == RemShieldState.REM_SILENCE_ACTIVE) {
                    current.remShieldProtectedSeconds + 1
                } else {
                    current.remShieldProtectedSeconds
                }

                // Tandem SWA + TMR Consolidation Loop: fire 1 cued card per >= 5.5s spindle-refractory gap
                // strictly during safe NREM rest windows (never colliding with 6s SWA burst or REM)
                var cuesDelivered = current.tmrCuesDeliveredTonight
                val nowMillis = System.currentTimeMillis()
                val elapsedSinceLastCueSec = if (lastTmrCueTimestampMillis == 0L) {
                    Double.MAX_VALUE
                } else {
                    (nowMillis - lastTmrCueTimestampMillis) / 1000.0
                }

                if (CognitiveLabEngine.shouldFireOvernightTmrCue(
                        allowTmrCues = current.synthesisParams.allowTmrCues,
                        isSwaPulseWindowActive = dspSynthesizer.isSwaPulseWindowActive,
                        isDeckArmed = current.isTmrDeckArmed,
                        hasCuedCards = latestArmedCuedCards.isNotEmpty(),
                        secondsSinceLastCue = elapsedSinceLastCueSec
                    )
                ) {
                    val card = latestArmedCuedCards[tmrCursorIndex % latestArmedCuedCards.size]
                    tmrCursorIndex = (tmrCursorIndex + 1) % latestArmedCuedCards.size
                    lastTmrCueTimestampMillis = nowMillis
                    cuesDelivered += 1

                    val motif = TmrAcousticMotif.fromKey(card.motifKey)
                    dspSynthesizer.triggerTmrMotif(motif, gain = 0.18f)
                    if (current.tmrWhisperEnabled && card.cueWord.isNotBlank()) {
                        launch {
                            delay(420L)
                            if (_uiState.value.isPlaying && _uiState.value.synthesisParams.allowTmrCues) {
                                whisperCueController.speakSoftCue(card.cueWord, volume = 0.16f)
                            }
                        }
                    }
                    launch {
                        cognitiveLabRepository.recordOvernightCueDelivered(card.id)
                    }
                }

                val timerMinutes = current.sleepTimerMinutes
                if (timerMinutes > 0 && newElapsed >= timerMinutes * 60) {
                    togglePlayback()
                    break
                }
                _uiState.update {
                    it.copy(
                        sessionElapsedSeconds = newElapsed,
                        hrvWindDownElapsedSeconds = newWindDownElapsed,
                        remShieldProtectedSeconds = newRemProtected,
                        tmrCuesDeliveredTonight = cuesDelivered
                    )
                }
            }
        }
    }

    companion object {
        fun computeExperimentStats(
            experiment: SleepExperimentEntity,
            allSessions: List<SleepSessionEntity>
        ): ExperimentStats {
            val armAProtocol = HrvBoostProtocol.fromStoredKey(experiment.armAProtocol)
                ?: HrvBoostProtocol.SWA_PINK_PULSES
            val armBProtocol = HrvBoostProtocol.fromStoredKey(experiment.armBProtocol)
                ?: HrvBoostProtocol.BASELINE_CONTROL

            val linked = allSessions.filter { it.experimentId == experiment.id }
            val armASessions = linked.filter { it.experimentArm == "A" }
            val armBSessions = linked.filter { it.experimentArm == "B" }

            val armAClean = armASessions.filter { it.confounderTags.isBlank() }
            val armBClean = armBSessions.filter { it.confounderTags.isBlank() }

            val armAAvg = armASessions.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()
            val armBAvg = armBSessions.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()
            val armACleanAvg = armAClean.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()
            val armBCleanAvg = armBClean.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average()

            val allDelta = if (armAAvg != null && armBAvg != null) armAAvg - armBAvg else null
            val cleanDelta = if (armACleanAvg != null && armBCleanAvg != null) armACleanAvg - armBCleanAvg else null

            // Balanced alternating arm assignment (A -> B -> A -> B)
            val nextArm = if (armASessions.size <= armBSessions.size) "A" else "B"
            val nextProtocol = if (nextArm == "A") armAProtocol else armBProtocol

            return ExperimentStats(
                experiment = experiment,
                armAProtocol = armAProtocol,
                armBProtocol = armBProtocol,
                armACount = armASessions.size,
                armBCount = armBSessions.size,
                armACleanCount = armAClean.size,
                armBCleanCount = armBClean.size,
                armAAvgRmssd = armAAvg,
                armBAvgRmssd = armBAvg,
                armACleanAvgRmssd = armACleanAvg,
                armBCleanAvgRmssd = armBCleanAvg,
                allNightsDeltaMs = allDelta,
                cleanNightsDeltaMs = cleanDelta,
                nextArm = nextArm,
                nextProtocol = nextProtocol
            )
        }

        fun computeProtocolLeaderboard(
            sessions: List<SleepSessionEntity>
        ): List<ProtocolPerformanceSummary> {
            if (sessions.isEmpty()) return emptyList()

            val grouped = sessions.groupBy { session ->
                if (session.therapyMode == SleepTherapyMode.HRV_BOOST.name) {
                    val proto = HrvBoostProtocol.fromStoredKey(session.hrvProtocol)
                        ?: HrvBoostProtocol.THETA_DELTA_CLASSIC
                    proto.name to proto.displayName
                } else {
                    "ADAPTIVE" to "Adaptive Sleep"
                }
            }

            return grouped.map { (keyPair, list) ->
                val cleanList = list.filter { it.confounderTags.isBlank() }
                ProtocolPerformanceSummary(
                    protocolKey = keyPair.first,
                    displayName = keyPair.second,
                    sessionCount = list.size,
                    cleanSessionCount = cleanList.size,
                    avgHrvRmssd = list.map { it.avgHrvRmssd }.average(),
                    cleanAvgHrvRmssd = cleanList.takeIf { it.isNotEmpty() }?.map { it.avgHrvRmssd }?.average(),
                    avgDeepSleepPercent = list.map { it.deepSleepPercent }.average().toInt()
                )
            }.sortedByDescending { it.cleanAvgHrvRmssd ?: it.avgHrvRmssd }
        }
    }
}
