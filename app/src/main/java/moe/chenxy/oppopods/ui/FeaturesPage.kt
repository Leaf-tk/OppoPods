package moe.chenxy.oppopods.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.pods.PromptVolumeDefaults
import moe.chenxy.oppopods.pods.SpatialAudioMode
import moe.chenxy.oppopods.ui.components.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** 功能页：主页剩下的声音、佩戴和「更多设置」。 */
@Composable
fun FeaturesPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    gameMode: Boolean = false,
    onGameModeChange: (Boolean) -> Unit = {},
    gameModeVisible: Boolean = true,
    eqVisible: Boolean = false,
    eqTitle: String = stringResource(R.string.sound_effects),
    eqCurrentName: String = "",
    onOpenEqualizer: () -> Unit = {},
    spatialAudioMode: Int = SpatialAudioMode.OFF,
    onSpatialAudioModeChange: (Int) -> Unit = {},
    spatialAudioVisible: Boolean = false,
    spatialSound: Boolean = false,
    onSpatialSoundChange: (Boolean) -> Unit = {},
    spatialSoundVisible: Boolean = false,
    promptVolumeVisible: Boolean = false,
    promptVolume: Int = PromptVolumeDefaults.DEFAULT,
    promptVolumeMin: Int = PromptVolumeDefaults.MIN,
    promptVolumeMax: Int = PromptVolumeDefaults.MAX,
    onPromptVolumeChange: (Int) -> Unit = {},
    fitDetectionVisible: Boolean = false,
    hearingEnhancementVisible: Boolean = false,
    hearingName: String = "",
    onOpenFitTest: () -> Unit = {},
    onOpenHearing: () -> Unit = {},
    gesturesVisible: Boolean = false,
    onOpenGestures: () -> Unit = {},
    autoPlayPauseVisible: Boolean = false,
    autoPlayPause: Boolean = false,
    onAutoPlayPauseChange: (Boolean) -> Unit = {},
    dualDeviceVisible: Boolean = false,
    dualDevice: Boolean = false,
    onDualDeviceChange: (Boolean) -> Unit = {},
    connectedDevicesVisible: Boolean = false,
    connectedDevices: List<moe.chenxy.oppopods.pods.ConnectedDevice> = emptyList(),
    connectedDevicesReceived: Boolean = false,
) {
    val spatialAudioModes = listOf(
        SpatialAudioMode.OFF,
        SpatialAudioMode.FIXED,
        SpatialAudioMode.HEAD_TRACKING,
    )
    val spatialAudioOptions = listOf(
        stringResource(R.string.off),
        stringResource(R.string.spatial_audio_fixed),
        stringResource(R.string.spatial_audio_head_tracking),
    )
    val spatialAudioSelectedIndex = spatialAudioModes
        .indexOf(spatialAudioMode.coerceIn(SpatialAudioMode.OFF, SpatialAudioMode.HEAD_TRACKING))
        .takeIf { it >= 0 }
        ?: 0

    val safePromptMin = promptVolumeMin.coerceIn(PromptVolumeDefaults.MIN, PromptVolumeDefaults.MAX)
    val safePromptMax = promptVolumeMax.coerceIn(safePromptMin, PromptVolumeDefaults.MAX)
    val clampedPromptVolume = promptVolume.coerceIn(safePromptMin, safePromptMax)
    var promptSliderValue by remember(clampedPromptVolume, safePromptMin, safePromptMax) {
        mutableFloatStateOf(clampedPromptVolume.toFloat())
    }
    val displayPromptLevel = promptSliderValue.roundToInt().coerceIn(safePromptMin, safePromptMax)
    val promptVolumeText = if (
        displayPromptLevel == PromptVolumeDefaults.MIN &&
        safePromptMin <= PromptVolumeDefaults.MIN
    ) {
        stringResource(R.string.prompt_volume_mute)
    } else {
        "${displayPromptLevel * 10}%"
    }
    val promptSteps = (safePromptMax - safePromptMin - 1).coerceAtLeast(0)
    val promptKeyPoints = if (safePromptMax > safePromptMin) {
        (safePromptMin..safePromptMax).map { it.toFloat() }
    } else {
        emptyList()
    }

    val pageBackdrop = LocalPageBackdrop.current
    LazyColumn(
        modifier = modifier.fillMaxSize().scrollEndHaptic(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        overscrollEffect = null,
    ) {
        item {
            androidx.compose.animation.AnimatedVisibility(
                visible = gameModeVisible || eqVisible || spatialAudioVisible || spatialSoundVisible || promptVolumeVisible,
                enter = androidx.compose.animation.expandVertically() +
                        androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() +
                        androidx.compose.animation.fadeOut(),
            ) {
                Column {
                    SmallTitle(text = stringResource(R.string.features_section_sound))
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        Column {
                            if (gameModeVisible) {
                                SwitchPreference(
                                    title = stringResource(R.string.game_mode),
                                    summary = stringResource(R.string.game_mode_summary),
                                    checked = gameMode,
                                    onCheckedChange = onGameModeChange,
                                )
                            }
                            if (eqVisible) {
                                ArrowPreference(
                                    title = eqTitle,
                                    onClick = onOpenEqualizer,
                                )
                            }
                            if (spatialAudioVisible) {
                                GlassDropdownPreference(
                                    title = stringResource(R.string.spatial_audio),
                                    items = spatialAudioOptions,
                                    selectedIndex = spatialAudioSelectedIndex,
                                    backdrop = pageBackdrop,
                                    onSelectedIndexChange = {
                                        onSpatialAudioModeChange(spatialAudioModes[it])
                                    },
                                )
                            }
                            if (spatialSoundVisible) {
                                SwitchPreference(
                                    title = stringResource(R.string.spatial_sound),
                                    summary = stringResource(R.string.spatial_sound_summary),
                                    checked = spatialSound,
                                    onCheckedChange = onSpatialSoundChange,
                                )
                            }
                            if (promptVolumeVisible) {
                                val rangeEnd = if (safePromptMax > safePromptMin) {
                                    safePromptMax.toFloat()
                                } else {
                                    (safePromptMin + 1).toFloat()
                                }
                                SliderPreference(
                                    title = stringResource(R.string.prompt_volume),
                                    value = promptSliderValue,
                                    onValueChange = { promptSliderValue = it },
                                    onValueChangeFinished = {
                                        onPromptVolumeChange(
                                            promptSliderValue.roundToInt().coerceIn(safePromptMin, safePromptMax),
                                        )
                                    },
                                    valueText = promptVolumeText,
                                    valueRange = safePromptMin.toFloat()..rangeEnd,
                                    steps = promptSteps,
                                    showKeyPoints = promptKeyPoints.isNotEmpty(),
                                    keyPoints = promptKeyPoints,
                                    enabled = safePromptMax > safePromptMin,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            androidx.compose.animation.AnimatedVisibility(
                visible = fitDetectionVisible || hearingEnhancementVisible || autoPlayPauseVisible || gesturesVisible,
                enter = androidx.compose.animation.expandVertically() +
                        androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() +
                        androidx.compose.animation.fadeOut(),
            ) {
                Column {
                    SmallTitle(text = stringResource(R.string.features_section_wearing))
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        Column {
                            if (gesturesVisible) {
                                ArrowPreference(
                                    title = stringResource(R.string.gesture_title),
                                    summary = stringResource(R.string.gesture_summary),
                                    onClick = onOpenGestures,
                                )
                            }
                            if (fitDetectionVisible) {
                                ArrowPreference(
                                    title = stringResource(R.string.fit_detection),
                                    summary = stringResource(R.string.fit_detection_summary),
                                    onClick = onOpenFitTest,
                                )
                            }
                            if (hearingEnhancementVisible) {
                                ArrowPreference(
                                    title = stringResource(R.string.hearing_title),
                                    summary = hearingName.ifBlank {
                                        stringResource(R.string.hearing_summary)
                                    },
                                    onClick = onOpenHearing,
                                )
                            }
                            if (autoPlayPauseVisible) {
                                SwitchPreference(
                                    title = stringResource(R.string.auto_play_pause),
                                    summary = stringResource(R.string.auto_play_pause_summary),
                                    checked = autoPlayPause,
                                    onCheckedChange = onAutoPlayPauseChange,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (dualDeviceVisible || connectedDevicesVisible) {
            item {
                androidx.compose.animation.AnimatedVisibility(
                    visible = dualDeviceVisible || connectedDevicesVisible,
                    enter = androidx.compose.animation.expandVertically() +
                            androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() +
                            androidx.compose.animation.fadeOut(),
                ) {
                    SmallTitle(text = stringResource(R.string.features_section_devices))
                }
            }
            item {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    Column {
                        if (dualDeviceVisible) {
                            SwitchPreference(
                                title = stringResource(R.string.dual_device),
                                summary = stringResource(R.string.dual_device_summary),
                                checked = dualDevice,
                                onCheckedChange = onDualDeviceChange,
                            )
                        }
                        if (connectedDevicesVisible && connectedDevicesReceived) {
                            if (connectedDevices.isEmpty()) {
                                top.yukonga.miuix.kmp.basic.BasicComponent(
                                    title = stringResource(R.string.dual_device_no_device),
                                )
                            } else {
                                connectedDevices.forEach { device ->
                                    val status = when {
                                        device.active -> stringResource(R.string.dual_device_active)
                                        device.connected -> stringResource(R.string.dual_device_connected)
                                        else -> stringResource(R.string.dual_device_disconnected)
                                    }
                                    top.yukonga.miuix.kmp.basic.BasicComponent(
                                        title = device.name.ifEmpty { device.mac },
                                        summary = status,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
