package moe.chenxy.oppopods.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.pods.GestureAssignment
import moe.chenxy.oppopods.pods.GestureCapability
import moe.chenxy.oppopods.pods.GestureNoiseMode
import moe.chenxy.oppopods.pods.GestureRow
import moe.chenxy.oppopods.pods.functionFor
import moe.chenxy.oppopods.pods.reportedFunctionFor
import moe.chenxy.oppopods.ui.components.GestureEarbudPreview
import moe.chenxy.oppopods.ui.components.LocalPageBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private sealed interface GestureChange {
    data class Function(val row: GestureRow, val side: Int, val value: Int) : GestureChange
    data class Cycle(val type: Int, val mask: Int) : GestureChange
}

private class TintBackdrop(private val color: Color) : Backdrop {
    override val isCoordinatesDependent: Boolean = false
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        drawRect(color)
    }
}

@Composable
fun GestureControlPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    connected: Boolean,
    capability: GestureCapability,
    assignments: List<GestureAssignment>?,
    cycles: Map<Int, Int>,
    onQuery: () -> Unit,
    onSetFunction: (GestureRow, Int, Int) -> Unit,
    onSetCycle: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val pageBackdrop = LocalPageBackdrop.current
    val surfaceColor = MiuixTheme.colorScheme.surface
    val tabBackdrop = remember(surfaceColor) { TintBackdrop(surfaceColor) }
    val saveFailedMessage = stringResource(R.string.gesture_save_failed)

    var side by rememberSaveable { mutableIntStateOf(1) }
    var leftPreviewAction by rememberSaveable { mutableIntStateOf(0) }
    var rightPreviewAction by rememberSaveable { mutableIntStateOf(0) }
    var pending by remember(connected, capability) { mutableStateOf<GestureChange?>(null) }

    LaunchedEffect(connected, capability) {
        if (connected && capability.rows.isNotEmpty()) {
            onQuery()
        }
    }

    LaunchedEffect(assignments, cycles, pending) {
        val change = pending ?: return@LaunchedEffect
        val confirmed = when (change) {
            is GestureChange.Function ->
                assignments?.reportedFunctionFor(change.row, change.side) == change.value
            is GestureChange.Cycle ->
                cycles[change.type] == change.mask
        }
        if (confirmed) {
            pending = null
        }
    }

    LaunchedEffect(pending) {
        if (pending != null) {
            delay(1_250)
            onQuery()
            delay(2_000)
            if (pending != null) {
                pending = null
                Toast.makeText(context, saveFailedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    var loadingTimedOut by remember(connected, capability) { mutableStateOf(false) }
    var loadAttempt by remember(connected, capability) { mutableIntStateOf(0) }
    val ready = (assignments != null || capability.rows.none { it.functions.isNotEmpty() }) &&
        (capability.noiseModes.isEmpty() || cycles.containsKey(capability.cycleType(side)))

    LaunchedEffect(connected, ready, loadAttempt) {
        loadingTimedOut = false
        if (connected && !ready) {
            if (loadAttempt > 0) onQuery()
            delay(3_250)
            loadingTimedOut = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding() + 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassSegmentedTabRow(
            tabs = listOf(
                stringResource(R.string.gesture_left),
                stringResource(R.string.gesture_right),
            ),
            selectedIndex = side - 1,
            onSelect = { if (connected) side = it + 1 },
            backdrop = tabBackdrop,
            surfaceAlpha = 0f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .alpha(if (connected) 1f else 0.5f),
        )

        AnimatedContent(
            targetState = side,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
            transitionSpec = {
                val direction = if (targetState > initialState) SlideDirection.Left else SlideDirection.Right
                val enter = slideIntoContainer(direction, tween(280)) { it / 3 } + fadeIn(tween(200))
                val exit = slideOutOfContainer(direction, tween(280)) { it / 3 } + fadeOut(tween(180))
                enter togetherWith exit
            },
            label = "Earbud gesture settings",
        ) { tabSide ->
            val active = tabSide == side
            val editable = connected && active
            val previewAction = if (tabSide == 1) leftPreviewAction else rightPreviewAction
            val previewRow = if (previewAction == 0) {
                capability.rows.firstOrNull { !it.isCall && it.wireAction == 1 }
            } else {
                capability.rows.firstOrNull { it.action == previewAction }
            }
            fun showPreview(row: GestureRow) {
                if (!editable) return
                if (tabSide == 1) leftPreviewAction = row.action else rightPreviewAction = row.action
            }

            Column(Modifier.fillMaxSize()) {
                GestureEarbudPreview(
                    side = tabSide,
                    action = (previewRow?.action ?: 1).takeIf { connected },
                    wireAction = (previewRow?.wireAction ?: 16).takeIf { connected },
                    playing = editable,
                    description = stringResource(
                        if (tabSide == 1) R.string.gesture_left else R.string.gesture_right
                    ),
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .scrollEndHaptic()
                        .overScrollVertical(),
                    contentPadding = PaddingValues(
                        bottom = contentPadding.calculateBottomPadding() + 24.dp,
                    ),
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!connected) {
                        item {
                            Text(
                                text = stringResource(R.string.calibration_connection_required),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    if (connected && !ready && loadingTimedOut) {
                        item {
                            Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                                BasicComponent(
                                    title = stringResource(R.string.gesture_retry),
                                    enabled = active,
                                    onClick = { loadAttempt++ },
                                )
                            }
                        }
                    }

                    for (isCall in listOf(false, true)) {
                        val rows = capability.rows.filter { it.isCall == isCall }
                        if (rows.isEmpty()) continue
                        item(key = if (isCall) "call_gestures" else "regular_gestures") {
                            Column {
                                if (isCall) {
                                    SmallTitle(text = stringResource(R.string.gesture_calls))
                                }
                                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                                    for (row in rows) {
                                        val title = stringResource(row.label())
                                        val current = assignments?.functionFor(row, tabSide)
                                        if (row.functions.isNotEmpty()) {
                                            key(editable, row.action) {
                                                GlassDropdownPreference(
                                                    title = title,
                                                    items = row.functions.map { stringResource(functionLabel(it)) },
                                                    selectedIndex = row.functions.indexOf(current),
                                                    backdrop = pageBackdrop,
                                                    enabled = editable && assignments != null && pending == null,
                                                    onExpandedChange = { if (it) showPreview(row) },
                                                    onSelectedIndexChange = { index ->
                                                        val function = row.functions[index]
                                                        if (editable && pending == null && current != function) {
                                                            pending = GestureChange.Function(row, tabSide, function)
                                                            onSetFunction(row, tabSide, function)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                        if (row.editsNoiseCycle &&
                                            (current == 8 || row.functions.isEmpty() || assignments == null)
                                        ) {
                                            val type = capability.cycleType(tabSide)
                                            val pendingCycle = (pending as? GestureChange.Cycle)
                                                ?.takeIf { it.type == type }
                                            GestureCycleDropdown(
                                                title = if (row.functions.isEmpty()) title
                                                else stringResource(R.string.gesture_cycle),
                                                modes = capability.noiseModes,
                                                mask = pendingCycle?.mask ?: cycles[type],
                                                backdrop = pageBackdrop,
                                                enabled = editable && (row.functions.isEmpty() || current == 8),
                                                canChange = pending == null,
                                                onOpen = { showPreview(row) },
                                                onChange = { mask ->
                                                    if (editable && pending == null && capability.supportsCycle(mask)) {
                                                        pending = GestureChange.Cycle(type, mask)
                                                        onSetCycle(tabSide, mask)
                                                    }
                                                },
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
    }
}

@Composable
private fun GestureCycleDropdown(
    title: String,
    modes: List<GestureNoiseMode>,
    mask: Int?,
    backdrop: Backdrop?,
    enabled: Boolean,
    canChange: Boolean,
    onOpen: () -> Unit,
    onChange: (Int) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val allowed = modes.fold(0) { result, mode -> result or mode.bit }
    val selected = (mask ?: 0) and allowed
    val names = modes.map { stringResource(noiseModeLabel(it.modeType)) }
    val summary = names.filterIndexed { i, _ -> selected and modes[i].bit != 0 }
        .joinToString(stringResource(R.string.gesture_mode_separator))
        .ifEmpty { stringResource(R.string.gesture_cycle_hint) }

    LaunchedEffect(enabled, mask) {
        if (!enabled || mask == null) showDialog = false
    }

    ArrowPreference(
        title = title,
        summary = summary,
        enabled = enabled && mask != null,
        onClick = {
            onOpen()
            showDialog = true
        },
    )

    GlassDialog(
        show = showDialog,
        backdrop = backdrop,
        onDismissRequest = { showDialog = false },
        title = title,
        summary = stringResource(R.string.gesture_cycle_hint),
    ) {
        modes.forEachIndexed { i, mode ->
            val checked = selected and mode.bit != 0
            val next = selected xor mode.bit
            val toggleAllowed = canChange && next.countOneBits() in 1..3
            CheckboxPreference(
                title = names[i],
                checked = checked,
                enabled = toggleAllowed,
                onCheckedChange = {
                    if (toggleAllowed) onChange(next)
                },
            )
        }
        GlassDialogButton(
            onClick = { showDialog = false },
            role = GlassDialogButtonRole.Primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        ) {
            Text(text = stringResource(R.string.done), style = MiuixTheme.textStyles.button)
        }
    }
}

private fun GestureRow.label(): Int = when (action) {
    1 -> if (isCall) R.string.gesture_button_press else R.string.gesture_tap
    2, 29 -> R.string.gesture_double_tap
    3, 30 -> R.string.gesture_triple_tap
    4 -> if (isCall) R.string.gesture_button_hold else R.string.gesture_touch_hold
    5 -> R.string.gesture_slide
    6, 31 -> R.string.gesture_touch_long_hold
    11, 27 -> R.string.gesture_touch_hold
    16, 32 -> R.string.gesture_squeeze
    17, 33 -> R.string.gesture_double_squeeze
    18, 34 -> R.string.gesture_triple_squeeze
    19, 20 -> R.string.gesture_squeeze_hold
    22, 35 -> R.string.gesture_squeeze_long_hold
    25, 37 -> R.string.gesture_button_hold
    26 -> R.string.gesture_button_double
    28 -> R.string.gesture_tap
    36 -> R.string.gesture_button_press
    else -> R.string.gesture_title
}

private fun functionLabel(function: Int): Int = when (function) {
    1 -> R.string.gesture_play_pause
    3 -> R.string.gesture_voice_assistant
    5 -> R.string.gesture_previous
    6 -> R.string.gesture_next
    7 -> R.string.gesture_volume
    8 -> R.string.gesture_noise_control
    10 -> R.string.gesture_switch_track
    11 -> R.string.gesture_volume_up
    12 -> R.string.gesture_volume_down
    13 -> R.string.gesture_switch_devices
    17 -> R.string.game_mode
    18 -> R.string.gesture_zen
    22 -> R.string.gesture_favorite
    28 -> R.string.gesture_decline
    29 -> R.string.gesture_answer
    else -> R.string.gesture_none
}

private fun noiseModeLabel(mode: Int): Int = when (mode) {
    2 -> R.string.transparency_title
    3 -> R.string.gesture_weak_nc
    4 -> R.string.gesture_strong_nc
    5 -> R.string.gesture_nc
    6 -> R.string.gesture_voice
    7 -> R.string.gesture_smart_nc
    10 -> R.string.adaptive_title
    else -> R.string.off
}
