package com.example.adaptivesleep.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.adaptivesleep.data.model.BedtimeConfounder
import com.example.adaptivesleep.data.model.BrainwaveBand
import com.example.adaptivesleep.data.model.HrvBoostProtocol
import com.example.adaptivesleep.data.model.SleepTherapyMode
import com.example.adaptivesleep.ui.components.AlarmWindowDialog
import com.example.adaptivesleep.ui.components.AudioControlsCard
import com.example.adaptivesleep.ui.components.HrvProtocolBanner
import com.example.adaptivesleep.ui.components.HrvProtocolSelectorRow
import com.example.adaptivesleep.ui.components.NightstandClock
import com.example.adaptivesleep.ui.components.OptionalBedtimeConfoundersBar
import com.example.adaptivesleep.ui.components.RemShieldAndTmrStrip
import com.example.adaptivesleep.ui.components.SimulationPanel
import com.example.adaptivesleep.ui.components.SleepModeSelector
import com.example.adaptivesleep.ui.components.SleepStageCard
import com.example.adaptivesleep.ui.components.SleepSummaryDialog
import com.example.adaptivesleep.ui.components.SmartAlarmCard
import com.example.adaptivesleep.ui.components.SmartAlarmDialog
import com.example.adaptivesleep.ui.components.TransducerCard
import com.example.adaptivesleep.ui.components.VitalsCard
import com.example.adaptivesleep.ui.components.WaveformVisualizer

private enum class AdaptiveSleepTab(val label: String) {
    NIGHTSTAND("Nightstand"),
    SLEEP_LAB("Sleep Lab"),
    TRENDS("Trends")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSleepScreen(
    viewModel: AdaptiveSleepViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val labState by viewModel.labState.collectAsStateWithLifecycle()
    val cognitiveState by viewModel.cognitiveState.collectAsStateWithLifecycle()
    val trendsState by viewModel.trendsState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(AdaptiveSleepTab.NIGHTSTAND) }
    var selectedLabSection by rememberSaveable { mutableStateOf(SleepLabSection.HRV_LAB) }
    var showAlarmWindowDialog by rememberSaveable { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.checkHealthConnectStatus()
    }

    // Back gesture from Sleep Lab or Trends returns cleanly to Nightstand tab
    BackHandler(enabled = selectedTab != AdaptiveSleepTab.NIGHTSTAND) {
        if (selectedTab == AdaptiveSleepTab.SLEEP_LAB) {
            viewModel.stopCalibrationPreview()
        }
        selectedTab = AdaptiveSleepTab.NIGHTSTAND
    }

    // OLED Nightstand Dimmed Mode Overlay (hides navigation bar for distraction-free darkness)
    if (uiState.isDimmedMode) {
        BackHandler {
            viewModel.toggleDimmedMode()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF020408))
                .clickable { viewModel.toggleDimmedMode() }
                .testTag("dimmed_mode_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                NightstandClock(isDimmed = true)
                Spacer(modifier = Modifier.height(18.dp))
                WaveformVisualizer(
                    carrierHz = uiState.synthesisParams.carrierFrequencyHz,
                    beatHz = uiState.synthesisParams.beatFrequencyHz,
                    targetBand = uiState.synthesisParams.targetBand,
                    mode = uiState.synthesisParams.acousticMode,
                    isPlaying = uiState.isPlaying,
                    isDimmed = true,
                    therapyMode = uiState.therapyMode,
                    breathEnvelope = uiState.breathEnvelope,
                    breathPacerDepth = uiState.synthesisParams.breathPacerDepth,
                    isSwaPulseWindowActive = uiState.isSwaPulseWindowActive,
                    swaPulseEnvelope = uiState.swaPulseEnvelope,
                    cardiacPulseEnvelope = uiState.cardiacPulseEnvelope,
                    remShieldState = uiState.synthesisParams.remShieldState,
                    tmrMotifEnvelope = uiState.tmrMotifEnvelope,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
                Spacer(modifier = Modifier.height(18.dp))
                val modeCaption = if (uiState.therapyMode == SleepTherapyMode.HRV_BOOST) {
                    uiState.selectedHrvProtocol.shortLabel
                } else {
                    uiState.vitals.sleepStage.displayName
                }
                Text(
                    text = "$modeCaption • ${uiState.vitals.heartRateBpm} BPM • ${uiState.vitals.hrvRmssdMillis.toInt()} ms HRV",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap anywhere to wake display",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF334155))
                )
            }
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF08090C),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                AdaptiveSleepTab.NIGHTSTAND -> "AdaptiveSleep"
                                AdaptiveSleepTab.SLEEP_LAB -> if (selectedLabSection == SleepLabSection.COGNITIVE_LAB) {
                                    "Cognitive Sleep Lab"
                                } else {
                                    "HRV Sleep Lab"
                                }
                                AdaptiveSleepTab.TRENDS -> "Sleep Trends"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC)
                            )
                        )
                        Text(
                            text = when (selectedTab) {
                                AdaptiveSleepTab.NIGHTSTAND -> uiState.therapyMode.subtitle
                                AdaptiveSleepTab.SLEEP_LAB -> if (selectedLabSection == SleepLabSection.COGNITIVE_LAB) {
                                    "Spindle TMR, MIT Dormio N1 & Morning Cognition"
                                } else {
                                    "Resonance Calibration & N-of-1 Crossover Studies"
                                }
                                AdaptiveSleepTab.TRENDS -> "HRV, REM-Shield & Cognitive Retention Lift"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = when {
                                    selectedTab == AdaptiveSleepTab.SLEEP_LAB && selectedLabSection == SleepLabSection.COGNITIVE_LAB -> Color(0xFF22D3EE)
                                    selectedTab == AdaptiveSleepTab.SLEEP_LAB -> Color(0xFF38BDF8)
                                    selectedTab == AdaptiveSleepTab.NIGHTSTAND && uiState.therapyMode == SleepTherapyMode.HRV_BOOST -> Color(0xFF34D399)
                                    else -> Color(0xFF64748B)
                                }
                            )
                        )
                    }
                },
                actions = {
                    if (selectedTab == AdaptiveSleepTab.NIGHTSTAND) {
                        IconButton(
                            onClick = { viewModel.toggleDimmedMode() },
                            modifier = Modifier.testTag("dim_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Brightness2,
                                contentDescription = "Dim Display for Sleep",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF08090C)
                )
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = Color(0xFF1E293B), thickness = 1.dp)
                NavigationBar(
                    containerColor = Color(0xFF0C101A),
                    windowInsets = WindowInsets.navigationBars,
                    tonalElevation = 0.dp
                ) {
                    val nightstandSelected = selectedTab == AdaptiveSleepTab.NIGHTSTAND
                    val labSelected = selectedTab == AdaptiveSleepTab.SLEEP_LAB
                    val trendsSelected = selectedTab == AdaptiveSleepTab.TRENDS
                    val activePillColor = if (uiState.therapyMode == SleepTherapyMode.HRV_BOOST) {
                        Color(0xFF10B981).copy(alpha = 0.22f)
                    } else {
                        Color(0xFF2563EB).copy(alpha = 0.25f)
                    }
                    val activeIconColor = if (uiState.therapyMode == SleepTherapyMode.HRV_BOOST) {
                        Color(0xFF34D399)
                    } else {
                        Color(0xFF93C5FD)
                    }

                    NavigationBarItem(
                        selected = nightstandSelected,
                        onClick = {
                            if (selectedTab == AdaptiveSleepTab.SLEEP_LAB) {
                                viewModel.stopCalibrationPreview()
                            }
                            selectedTab = AdaptiveSleepTab.NIGHTSTAND
                        },
                        icon = {
                            Icon(
                                imageVector = if (nightstandSelected) Icons.Filled.Bedtime else Icons.Outlined.Bedtime,
                                contentDescription = "Nightstand Tab"
                            )
                        },
                        label = { Text(AdaptiveSleepTab.NIGHTSTAND.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = activeIconColor,
                            selectedTextColor = activeIconColor,
                            indicatorColor = activePillColor,
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.testTag("nav_tab_nightstand")
                    )

                    NavigationBarItem(
                        selected = labSelected,
                        onClick = { selectedTab = AdaptiveSleepTab.SLEEP_LAB },
                        icon = {
                            Icon(
                                imageVector = if (labSelected) Icons.Filled.Science else Icons.Outlined.Science,
                                contentDescription = "Sleep Lab Tab"
                            )
                        },
                        label = { Text(AdaptiveSleepTab.SLEEP_LAB.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF38BDF8),
                            selectedTextColor = Color(0xFF38BDF8),
                            indicatorColor = Color(0xFF0EA5E9).copy(alpha = 0.22f),
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.testTag("nav_tab_sleep_lab")
                    )

                    NavigationBarItem(
                        selected = trendsSelected,
                        onClick = {
                            if (selectedTab == AdaptiveSleepTab.SLEEP_LAB) {
                                viewModel.stopCalibrationPreview()
                            }
                            selectedTab = AdaptiveSleepTab.TRENDS
                        },
                        icon = {
                            Icon(
                                imageVector = if (trendsSelected) Icons.Filled.Insights else Icons.Outlined.Insights,
                                contentDescription = "Trends Tab"
                            )
                        },
                        label = { Text(AdaptiveSleepTab.TRENDS.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF34D399),
                            selectedTextColor = Color(0xFF34D399),
                            indicatorColor = Color(0xFF10B981).copy(alpha = 0.22f),
                            unselectedIconColor = Color(0xFF64748B),
                            unselectedTextColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.testTag("nav_tab_trends")
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            AdaptiveSleepTab.NIGHTSTAND -> {
                NightstandTabContent(
                    uiState = uiState,
                    onRequestHealthPermissions = {
                        healthPermissionLauncher.launch(viewModel.healthConnectManager.permissions)
                    },
                    onSelectTherapyMode = { viewModel.setTherapyMode(it) },
                    onSelectHrvProtocol = { viewModel.setHrvProtocol(it) },
                    onToggleRemShield = { viewModel.setRemShieldEnabled(it) },
                    onToggleConfounder = { viewModel.toggleConfounderTag(it) },
                    onClearConfounders = { viewModel.clearConfounderTags() },
                    onOpenSleepLab = {
                        selectedLabSection = SleepLabSection.HRV_LAB
                        selectedTab = AdaptiveSleepTab.SLEEP_LAB
                    },
                    onOpenCognitiveLab = {
                        selectedLabSection = SleepLabSection.COGNITIVE_LAB
                        selectedTab = AdaptiveSleepTab.SLEEP_LAB
                    },
                    onRestartHrvWindDown = { viewModel.restartHrvWindDown() },
                    onTogglePlayback = { viewModel.togglePlayback() },
                    onSetSleepTimer = { viewModel.setSleepTimer(it) },
                    onRefreshRealData = { viewModel.refreshRealHealthData() },
                    onSelectAcousticMode = { viewModel.setAcousticModeOverride(it) },
                    onToggleSmartAlarm = { isEnabled ->
                        viewModel.updateSmartAlarmConfig(
                            enabled = isEnabled,
                            startHour = uiState.smartAlarmConfig.windowStartHour,
                            startMinute = uiState.smartAlarmConfig.windowStartMinute,
                            endHour = uiState.smartAlarmConfig.windowEndHour,
                            endMinute = uiState.smartAlarmConfig.windowEndMinute
                        )
                    },
                    onEditAlarmWindow = { showAlarmWindowDialog = true },
                    onTestAlarm = { viewModel.testAlarmNow() },
                    onCarrierChanged = { viewModel.setBaseCarrier(it) },
                    onNoiseTypeChanged = { viewModel.setNoiseType(it) },
                    onNoiseVolumeChanged = { viewModel.setNoiseVolume(it) },
                    onNoiseCutoffChanged = { viewModel.setNoiseFilterCutoff(it) },
                    onMasterVolumeChanged = { viewModel.setMasterVolume(it) },
                    onToggleSimulation = { viewModel.setSimulationMode(it) },
                    onSimulateStage = { viewModel.simulateStage(it) },
                    onSimulateSpike = { viewModel.simulateSpike() },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AdaptiveSleepTab.SLEEP_LAB -> {
                SleepLabScreen(
                    selectedSection = selectedLabSection,
                    onSelectSection = { section ->
                        if (section == SleepLabSection.COGNITIVE_LAB) {
                            viewModel.stopCalibrationPreview()
                        }
                        selectedLabSection = section
                    },
                    labState = labState,
                    cognitiveState = cognitiveState,
                    vitals = uiState.vitals,
                    isSleepSessionPlaying = uiState.isPlaying,
                    activeTransducer = uiState.activeTransducer,
                    onSelectCalibrationBpm = { viewModel.setCalibrationTestBpm(it) },
                    onToggleCalibrationPreview = { viewModel.toggleCalibrationPreview() },
                    onSaveResonanceBpm = { viewModel.savePersonalResonanceBpm(it) },
                    onToggleHapticPacer = { viewModel.setHapticBreathPacerEnabled(it) },
                    onStartExperiment = { viewModel.startLabExperiment(it) },
                    onCompleteExperiment = { viewModel.completeActiveExperiment() },
                    onStopExperiment = { viewModel.stopActiveExperiment() },
                    onDeleteExperiment = { viewModel.deleteExperiment(it) },
                    onSelectProtocolAndGoNightstand = { protocol ->
                        viewModel.stopCalibrationPreview()
                        viewModel.setHrvProtocol(protocol)
                        selectedTab = AdaptiveSleepTab.NIGHTSTAND
                    },
                    onAddTmrCard = { front, back, cue, motif -> viewModel.addTmrCard(front, back, cue, motif) },
                    onDeleteTmrCard = { viewModel.deleteTmrCard(it) },
                    onPreviewTmrMotif = { motif, cue -> viewModel.previewTmrMotif(motif, cue) },
                    onToggleTmrWhisper = { viewModel.setTmrWhisperEnabled(it) },
                    onArmTmrDeck = { viewModel.armTmrDeckForTonight() },
                    onDisarmTmrDeck = { viewModel.disarmTmrDeck() },
                    onStartPreSleepDrill = { viewModel.startPreSleepDrill() },
                    onRevealDrillAnswer = { viewModel.revealPreSleepDrillAnswer() },
                    onNextDrillCard = { viewModel.nextPreSleepDrillCard() },
                    onCloseDrill = { viewModel.closePreSleepDrill() },
                    onDormioPromptChanged = { viewModel.updateDormioPrompt(it) },
                    onDormioUpdateConfig = { d, h, c -> viewModel.updateDormioConfig(d, h, c) },
                    onStartDormioNap = { viewModel.startDormioNap() },
                    onTriggerDormioN1Early = { viewModel.triggerDormioN1Early() },
                    onTriggerDormioWakeCaptureNow = { viewModel.triggerDormioWakeCaptureNow() },
                    onStopDormioNap = { viewModel.stopDormioNap() },
                    onSaveDormioInsight = { text, cont -> viewModel.saveDormioInsight(text, cont) },
                    onDeleteDormioInsight = { viewModel.deleteDormioInsight(it) },
                    onSelectFluidNBackLevel = { viewModel.setFluidNBackLevel(it) },
                    onStartMorningCheck = { includeRecall -> viewModel.startMorningCheck(includeRecall) },
                    onRevealMorningRecallAnswer = { viewModel.revealMorningRecallAnswer() },
                    onGradeMorningRecallCard = { recalled -> viewModel.gradeMorningRecallCard(recalled) },
                    onTapFluidMatch = { viewModel.tapFluidSprintMatch() },
                    onDismissMorningCheck = { viewModel.dismissMorningCheck() },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AdaptiveSleepTab.TRENDS -> {
                TrendsScreen(
                    trendsState = trendsState,
                    onSelectTimeframe = { viewModel.setTrendsTimeframe(it) },
                    onSelectModeFilter = { viewModel.setTrendsModeFilter(it) },
                    onToggleCleanNightsOnly = { viewModel.setTrendsCleanNightsOnly(it) },
                    onDeleteSession = { viewModel.deleteSession(it) },
                    onStartSessionClick = { selectedTab = AdaptiveSleepTab.NIGHTSTAND },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    // Smart Alarm Trigger Modal (Gentle Wake-Up)
    if (uiState.smartAlarmConfig.isAlarmRinging) {
        SmartAlarmDialog(
            alarmConfig = uiState.smartAlarmConfig,
            onDismiss = { viewModel.dismissAlarm() },
            onSnooze = { viewModel.snoozeAlarm(9) }
        )
    }

    // Alarm Window Configuration Dialog
    if (showAlarmWindowDialog) {
        AlarmWindowDialog(
            initialStartHour = uiState.smartAlarmConfig.windowStartHour,
            initialStartMinute = uiState.smartAlarmConfig.windowStartMinute,
            initialEndHour = uiState.smartAlarmConfig.windowEndHour,
            initialEndMinute = uiState.smartAlarmConfig.windowEndMinute,
            onConfirm = { sH, sM, eH, eM ->
                viewModel.updateSmartAlarmConfig(
                    enabled = true,
                    startHour = sH,
                    startMinute = sM,
                    endHour = eH,
                    endMinute = eM
                )
                showAlarmWindowDialog = false
            },
            onDismiss = { showAlarmWindowDialog = false }
        )
    }

    // Sleep Session Summary Insights Dialog
    uiState.sessionSummary?.let { summary ->
        SleepSummaryDialog(
            summary = summary,
            onDismiss = { viewModel.dismissSummary() }
        )
    }
}

@Composable
private fun NightstandTabContent(
    uiState: AdaptiveSleepUiState,
    onRequestHealthPermissions: () -> Unit,
    onSelectTherapyMode: (SleepTherapyMode) -> Unit,
    onSelectHrvProtocol: (HrvBoostProtocol) -> Unit,
    onToggleRemShield: (Boolean) -> Unit,
    onToggleConfounder: (BedtimeConfounder) -> Unit,
    onClearConfounders: () -> Unit,
    onOpenSleepLab: () -> Unit,
    onOpenCognitiveLab: () -> Unit,
    onRestartHrvWindDown: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onRefreshRealData: () -> Unit,
    onSelectAcousticMode: (com.example.adaptivesleep.data.model.AcousticMode?) -> Unit,
    onToggleSmartAlarm: (Boolean) -> Unit,
    onEditAlarmWindow: () -> Unit,
    onTestAlarm: () -> Unit,
    onCarrierChanged: (Float) -> Unit,
    onNoiseTypeChanged: (com.example.adaptivesleep.data.model.NoiseType) -> Unit,
    onNoiseVolumeChanged: (Float) -> Unit,
    onNoiseCutoffChanged: (Float) -> Unit,
    onMasterVolumeChanged: (Float) -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulateStage: (com.example.adaptivesleep.data.model.SleepStage) -> Unit,
    onSimulateSpike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHrvBoost = uiState.therapyMode == SleepTherapyMode.HRV_BOOST

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Health Connect Status Banner (if permissions needed)
        if (uiState.isHealthConnectAvailable && !uiState.hasHealthPermissions) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_connect_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Connect Google Health Connect",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color(0xFFF1F5F9),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Read real-time SleepSession, HR & HRV from your wearable.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF94A3B8)
                                    )
                                )
                            }
                        }
                        Button(
                            onClick = onRequestHealthPermissions,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF38BDF8),
                                contentColor = Color(0xFF0F172A)
                            ),
                            modifier = Modifier.testTag("grant_health_permissions_button")
                        ) {
                            Text("Connect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Sleep Therapy Mode Switcher (Adaptive Sleep vs HRV Boost)
        item {
            SleepModeSelector(
                selectedMode = uiState.therapyMode,
                onSelectMode = onSelectTherapyMode
            )
        }

        // 2b. Selectable Science Protocols + Active N-of-1 Lab Banner
        item {
            HrvProtocolSelectorRow(
                visible = isHrvBoost,
                selectedProtocol = uiState.selectedHrvProtocol,
                activeExperimentSummary = uiState.activeExperimentTonightSummary,
                onSelectProtocol = onSelectHrvProtocol,
                onOpenSleepLab = onOpenSleepLab
            )
        }

        // 3. HRV Boost Protocol Status Banner (Animated reveal when HRV Boost is selected)
        item {
            HrvProtocolBanner(
                visible = isHrvBoost,
                protocol = uiState.selectedHrvProtocol,
                phase = uiState.synthesisParams.hrvBoostPhase,
                transducerType = uiState.activeTransducer,
                personalResonanceBpm = uiState.personalResonanceBpm,
                isPlaying = uiState.isPlaying,
                windDownRemainingSeconds = uiState.hrvWindDownRemainingSeconds,
                breathPacerDepth = uiState.synthesisParams.breathPacerDepth,
                breathEnvelope = uiState.breathEnvelope,
                isBreathInhaling = uiState.isBreathInhaling,
                swaPulseEnabled = uiState.synthesisParams.swaPulseEnabled,
                isSwaPulseWindowActive = uiState.isSwaPulseWindowActive,
                cardiacDecelDepth = uiState.synthesisParams.cardiacDecelDepth,
                cardiacTargetBpm = uiState.synthesisParams.cardiacTargetBpm,
                onRestartWindDown = onRestartHrvWindDown
            )
        }

        // 3b. REM-Shield Zero-Noise-Loss Control & Live TMR Armed Chip
        item {
            RemShieldAndTmrStrip(
                remShieldEnabled = uiState.remShieldEnabled,
                remShieldState = uiState.synthesisParams.remShieldState,
                remShieldProtectedSeconds = uiState.remShieldProtectedSeconds,
                isPlaying = uiState.isPlaying,
                isTmrDeckArmed = uiState.isTmrDeckArmed,
                tmrWhisperEnabled = uiState.tmrWhisperEnabled,
                tmrArmedCuedCount = uiState.tmrArmedCuedCount,
                tmrCuesDeliveredTonight = uiState.tmrCuesDeliveredTonight,
                onToggleRemShield = onToggleRemShield,
                onOpenCognitiveLab = onOpenCognitiveLab
            )
        }

        // 3c. Optional Zero-Friction Bedtime Confounders Bar
        item {
            OptionalBedtimeConfoundersBar(
                selectedTags = uiState.activeConfounderTags,
                onToggleTag = onToggleConfounder,
                onClearTags = onClearConfounders
            )
        }

        // 4. Nightstand Clock & Real-Time Waveform Visualizer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isHrvBoost) Color(0xFF10B981).copy(alpha = 0.35f) else Color(0xFF1E293B)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NightstandClock(isDimmed = false)

                    Spacer(modifier = Modifier.height(16.dp))

                    WaveformVisualizer(
                        carrierHz = uiState.synthesisParams.carrierFrequencyHz,
                        beatHz = uiState.synthesisParams.beatFrequencyHz,
                        targetBand = uiState.synthesisParams.targetBand,
                        mode = uiState.synthesisParams.acousticMode,
                        isPlaying = uiState.isPlaying,
                        isDimmed = false,
                        therapyMode = uiState.therapyMode,
                        breathEnvelope = uiState.breathEnvelope,
                        breathPacerDepth = uiState.synthesisParams.breathPacerDepth,
                        isSwaPulseWindowActive = uiState.isSwaPulseWindowActive,
                        swaPulseEnvelope = uiState.swaPulseEnvelope,
                        cardiacPulseEnvelope = uiState.cardiacPulseEnvelope,
                        remShieldState = uiState.synthesisParams.remShieldState,
                        tmrMotifEnvelope = uiState.tmrMotifEnvelope
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val band = uiState.synthesisParams.targetBand
                    val beatHzStr = String.format("%.1f", uiState.synthesisParams.beatFrequencyHz)
                    val carrierHzStr = String.format("%.1f", uiState.synthesisParams.carrierFrequencyHz)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${band.name} $beatHzStr Hz",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = if (isHrvBoost) {
                                    Color(0xFF34D399)
                                } else {
                                    when (band) {
                                        BrainwaveBand.DELTA -> Color(0xFF818CF8)
                                        BrainwaveBand.THETA -> Color(0xFF38BDF8)
                                        BrainwaveBand.ALPHA -> Color(0xFFFBBF24)
                                        BrainwaveBand.BETA -> Color(0xFF34D399)
                                    }
                                },
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "•  Carrier $carrierHzStr Hz",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF94A3B8)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Master Session Play / Stop Button
                    Button(
                        onClick = onTogglePlayback,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("master_playback_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                uiState.isPlaying -> Color(0xFFEF4444)
                                isHrvBoost -> Color(0xFF10B981)
                                else -> Color(0xFF2563EB)
                            },
                            contentColor = if (!uiState.isPlaying && isHrvBoost) Color(0xFF042F2E) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Stop Sleep Session" else "Start Sleep Session",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                uiState.isPlaying -> {
                                    val mins = uiState.sessionElapsedSeconds / 60
                                    val secs = uiState.sessionElapsedSeconds % 60
                                    String.format("STOP SESSION (%02d:%02d)", mins, secs)
                                }
                                isHrvBoost -> "START HRV BOOST SLEEP"
                                else -> "START ADAPTIVE SLEEP AID"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Sleep Timer Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Sleep Timer",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Auto-Shutoff Timer:",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "All Night",
                            15 to "15m",
                            30 to "30m",
                            45 to "45m",
                            60 to "60m"
                        ).forEach { (mins, label) ->
                            FilterChip(
                                selected = uiState.sleepTimerMinutes == mins,
                                onClick = { onSetSleepTimer(mins) },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isHrvBoost) Color(0xFF34D399) else Color(0xFF38BDF8),
                                    selectedLabelColor = Color(0xFF0F172A)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("timer_chip_$mins")
                            )
                        }
                    }
                }
            }
        }

        // 5. Current Sleep Stage Card
        item {
            SleepStageCard(
                vitals = uiState.vitals,
                targetBand = uiState.synthesisParams.targetBand
            )
        }

        // 6. Physiological Vitals (Heart Rate & HRV)
        item {
            VitalsCard(
                vitals = uiState.vitals,
                isSimulationMode = uiState.isSimulationMode,
                onRefreshRealData = onRefreshRealData
            )
        }

        // 7. Transducer & Output Routing Card
        item {
            TransducerCard(
                activeTransducer = uiState.activeTransducer,
                deviceDescription = uiState.activeDeviceDescription,
                activeMode = uiState.synthesisParams.acousticMode,
                manualOverride = uiState.manualModeOverride,
                onSelectMode = onSelectAcousticMode
            )
        }

        // 8. Smart Alarm Card
        item {
            SmartAlarmCard(
                alarmConfig = uiState.smartAlarmConfig,
                onToggle = onToggleSmartAlarm,
                onEditWindow = onEditAlarmWindow,
                onTestAlarm = onTestAlarm
            )
        }

        // 9. Audio Tuning & Noise Masking
        item {
            AudioControlsCard(
                carrierHz = uiState.baseCarrierHz,
                beatHz = uiState.synthesisParams.beatFrequencyHz,
                noiseType = uiState.noiseType,
                noiseVolume = uiState.noiseVolume,
                noiseFilterCutoffHz = uiState.noiseFilterCutoffHz,
                masterVolume = uiState.masterVolume,
                onCarrierChanged = onCarrierChanged,
                onNoiseTypeChanged = onNoiseTypeChanged,
                onNoiseVolumeChanged = onNoiseVolumeChanged,
                onNoiseCutoffChanged = onNoiseCutoffChanged,
                onMasterVolumeChanged = onMasterVolumeChanged
            )
        }

        // 10. Interactive Testing & Simulation Panel
        item {
            SimulationPanel(
                isSimulationMode = uiState.isSimulationMode,
                isHealthConnectAvailable = uiState.isHealthConnectAvailable,
                onToggleSimulation = onToggleSimulation,
                onSimulateStage = onSimulateStage,
                onSimulateSpike = onSimulateSpike
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
