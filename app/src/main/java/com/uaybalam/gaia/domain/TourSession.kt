package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.config.TourConfig
import com.uaybalam.gaia.core.garden.AlignmentFlow
import com.uaybalam.gaia.core.tour.TourCondition
import com.uaybalam.gaia.core.tour.TourEffect
import com.uaybalam.gaia.core.tour.TourEnd
import com.uaybalam.gaia.core.tour.TourId
import com.uaybalam.gaia.core.tour.TourReducer
import com.uaybalam.gaia.core.tour.TourResult
import com.uaybalam.gaia.core.tour.TourSignal
import com.uaybalam.gaia.core.tour.TourState
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

class TourSession(
    private val settings: SettingsSession,
    private val garden: GardenSession,
    private val plans: PlanSession,
    private val panes: InspectorPanes,
    display: IndoorDisplay,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<TourState?>(null)

    val state: StateFlow<TourState?> = _state.asStateFlow()

    val context: StateFlow<Set<TourCondition>> =
        combine(display.inVolume, garden.state, plans.state) { inVolume, g, p ->
            buildSet {
                add(if (inVolume) TourCondition.VOLUME else TourCondition.MAIN_AREA)
                if (!AlignmentFlow.canEdit(g.align, p.plan)) add(TourCondition.NOT_ALIGNED)
            }
        }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, setOf(TourCondition.MAIN_AREA, TourCondition.NOT_ALIGNED))

    private val _controlsShown = MutableStateFlow(false)

    val controlsShown: StateFlow<Boolean> = _controlsShown.asStateFlow()

    private var windowAsked = false
    private var autoStart: Job? = null

    init {
        scope.launch {
            panes.pane.drop(1).collect { pane -> paneSignal(pane)?.let(::signal) }
        }
        scope.launch {
            garden.toolChosen.collect { tool -> toolSignal(tool)?.let(::signal) }
        }
        scope.launch {
            garden.dockShown.collect { onDockShown() }
        }
        scope.launch {
            context.drop(1).collect { now ->
                if (TourCondition.NOT_ALIGNED !in now) signal(TourSignal.ALIGNED)
                _state.value?.let { apply(TourReducer.recheck(it, now)) }
            }
        }
        scope.launch {
            garden.state.map { it.stageOpen }.distinctUntilChanged().drop(1).collect { open ->
                autoStart?.cancel()
                val running = _state.value
                if (open) {
                    if (running?.tour == TourId.WINDOW) end(running, TourReducer.replace(running))
                } else if (running?.tour == TourId.GARDEN) {
                    end(running, TourReducer.replace(running))
                }
            }
        }
    }

    fun onWindowShown() {
        if (windowAsked) return
        windowAsked = true
        autoStart(TourId.WINDOW)
    }

    private fun onDockShown() = autoStart(TourId.GARDEN)

    fun start(tour: TourId) {
        autoStart?.cancel()
        _state.value?.let { end(it, TourReducer.replace(it)) }
        apply(TourReducer.start(tour, context.value, auto = false))
    }

    fun next() {
        _state.value?.let { apply(TourReducer.next(it, context.value)) }
    }

    fun back() {
        _state.value?.let { apply(TourReducer.back(it, context.value)) }
    }

    fun skip() {
        _state.value?.let { apply(TourReducer.skip(it)) }
    }

    fun practice(done: TourSignal) {
        GaiaLog.evt("tour_practice", "done" to done.name.lowercase())
        signal(done)
    }

    fun showControls() {
        _controlsShown.value = true
        GaiaLog.evt("controls_shown")
    }

    fun closeControls() {
        _controlsShown.value = false
    }

    fun setGardenTourDue(due: Boolean) = settings.setTourDone(TourId.GARDEN, !due)

    fun resetDone() {
        TourId.entries.forEach { settings.setTourDone(it, false) }
        windowAsked = false
    }

    fun markAllDone() {
        autoStart?.cancel()
        _state.value?.let { end(it, TourReducer.replace(it)) }
        TourId.entries.forEach { settings.setTourDone(it, true) }
    }

    private fun autoStart(tour: TourId) {
        autoStart?.cancel()
        autoStart =
            scope.launch {
                settings.loaded.first { it }
                if (settings.state.value.tourDone(tour)) return@launch
                if (tour == TourId.GARDEN) context.first { TourCondition.NOT_ALIGNED !in it }
                delay(TourConfig.AUTO_START_DELAY_MS)
                val wanted = if (tour == TourId.GARDEN) garden.state.value.stageOpen else !garden.state.value.stageOpen
                if (!wanted || _state.value != null || settings.state.value.tourDone(tour)) return@launch
                apply(TourReducer.start(tour, context.value, auto = true))
            }
    }

    private fun signal(signal: TourSignal) {
        _state.value?.let { apply(TourReducer.signal(it, signal, context.value)) }
    }

    private fun end(state: TourState, result: TourResult) {
        val done = result.ended == TourEnd.FINISHED || result.ended == TourEnd.SKIPPED || state.tour == TourId.WINDOW
        apply(result, done)
    }

    private fun apply(result: TourResult, markDone: Boolean? = null) {
        val before = _state.value
        result.events.forEach(GaiaLog::emit)
        _state.value = result.state
        if (result.ended != null && before != null) {
            val done = markDone ?: (result.ended == TourEnd.FINISHED || result.ended == TourEnd.SKIPPED)
            if (done) settings.setTourDone(before.tour, true)
        }
        when (result.entered?.effect) {
            TourEffect.SHOW_SUMMARY -> panes.show(InspectorPane.SUMMARY)
            null -> Unit
        }
    }

    private fun paneSignal(pane: InspectorPane): TourSignal? =
        when (pane) {
            InspectorPane.PLANS -> TourSignal.PLANS_OPENED
            InspectorPane.PLOT -> TourSignal.PLOT_OPENED
            InspectorPane.ADD -> TourSignal.ADD_OPENED
            InspectorPane.SHOPPING -> TourSignal.SHOPPING_OPENED
            InspectorPane.SETTINGS -> TourSignal.SETTINGS_OPENED
            InspectorPane.SUMMARY -> null
        }

    private fun toolSignal(tool: DockTool): TourSignal? =
        when (tool) {
            DockTool.ADD -> TourSignal.TOOL_ADD
            DockTool.SELECT -> TourSignal.TOOL_SELECT
            DockTool.MEASURE -> TourSignal.TOOL_MEASURE
            DockTool.BOUNDARY -> TourSignal.TOOL_BOUNDARY
            DockTool.PINS -> TourSignal.TOOL_PINS
            DockTool.SUN -> TourSignal.TOOL_SUN
            DockTool.SITE -> TourSignal.TOOL_SITE
            DockTool.PROBES -> null
        }
}
