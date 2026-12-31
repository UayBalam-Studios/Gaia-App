package com.uaybalam.gaia.domain

import com.pico.spatial.core.ecs.Entity
import com.uaybalam.gaia.config.BuyFromStage
import com.uaybalam.gaia.config.LightMode
import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.core.catalog.CatalogItem
import com.uaybalam.gaia.core.catalog.CatalogState
import com.uaybalam.gaia.core.config.AlignConfig
import com.uaybalam.gaia.core.config.DragMode
import com.uaybalam.gaia.core.config.EditorConfig
import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.config.DockConfig
import com.uaybalam.gaia.core.config.LinkConfig
import com.uaybalam.gaia.core.config.PickConfig
import com.uaybalam.gaia.core.config.SafetyConfig
import com.uaybalam.gaia.core.editor.EditorIntent
import com.uaybalam.gaia.core.editor.EditorMode
import com.uaybalam.gaia.core.editor.EditorNotice
import com.uaybalam.gaia.core.editor.NudgeDir
import com.uaybalam.gaia.core.garden.AlignEvent
import com.uaybalam.gaia.core.garden.AlignMath
import com.uaybalam.gaia.core.garden.AlignNotice
import com.uaybalam.gaia.core.garden.AlignState
import com.uaybalam.gaia.core.garden.AlignStep
import com.uaybalam.gaia.core.garden.AlignSource
import com.uaybalam.gaia.core.garden.AlignTransform
import com.uaybalam.gaia.core.garden.AlignmentFlow
import com.uaybalam.gaia.core.garden.AnchorRequest
import com.uaybalam.gaia.core.garden.ControllerMap
import com.uaybalam.gaia.core.garden.DockDrag
import com.uaybalam.gaia.core.garden.DockEvent
import com.uaybalam.gaia.core.garden.DockFollow
import com.uaybalam.gaia.core.garden.DockOcclusion
import com.uaybalam.gaia.core.garden.DragSlop
import com.uaybalam.gaia.core.garden.GardenMenuPlacement
import com.uaybalam.gaia.core.garden.FadeItem
import com.uaybalam.gaia.core.garden.FadePlanner
import com.uaybalam.gaia.core.garden.HmdSample
import com.uaybalam.gaia.core.garden.ItemPick
import com.uaybalam.gaia.core.garden.LodPlanner
import com.uaybalam.gaia.core.garden.LodState
import com.uaybalam.gaia.core.garden.MarkerId
import com.uaybalam.gaia.core.garden.MenuPose
import com.uaybalam.gaia.core.garden.MotionState
import com.uaybalam.gaia.core.garden.PadCommand
import com.uaybalam.gaia.core.garden.PlaceMath
import com.uaybalam.gaia.core.garden.PressInput
import com.uaybalam.gaia.core.garden.QuickMenuPlacement
import com.uaybalam.gaia.core.garden.RecenterDetector
import com.uaybalam.gaia.core.garden.ReleaseRewind
import com.uaybalam.gaia.core.garden.StepCardFollow
import com.uaybalam.gaia.core.garden.UserPose
import com.uaybalam.gaia.core.geo.GeoPoint
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.log.Evt
import com.uaybalam.gaia.core.plan.North
import com.uaybalam.gaia.core.plan.NorthSource
import com.uaybalam.gaia.core.plan.PinKind
import com.uaybalam.gaia.core.plan.PlanAction
import com.uaybalam.gaia.core.plan.Rejection
import com.uaybalam.gaia.core.plan.SunMode
import com.uaybalam.gaia.core.plan.SunSettings
import com.uaybalam.gaia.core.safety.SafetySchedule
import com.uaybalam.gaia.core.sun.SunClock
import com.uaybalam.gaia.data.catalog.CatalogSource
import com.uaybalam.gaia.data.controller.PadSource
import com.uaybalam.gaia.data.hmd.HmdPoseSource
import com.uaybalam.gaia.data.permissions.PermissionGate
import com.uaybalam.gaia.ecs.DragSample
import com.uaybalam.gaia.ecs.GestureSink
import com.uaybalam.gaia.ecs.TapSample
import com.uaybalam.gaia.ecs.TapTarget
import com.uaybalam.gaia.log.GaiaLog
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class OpenSource(val evt: String) { BUTTON("button"), CARD("card"), DEBUG("debug") }

enum class CloseReason(val evt: String) {
    USER("user"),
    SYSTEM("system"),
    BUY("buy"),
    PLAN("plan"),
    REOPEN("reopen"),
    DEBUG("debug"),

    CLOSE_APP("close_app"),
}

enum class NoticeKey(val key: String) {
    TOO_FAR("too_far"),
    WALK_CLOSER("walk_closer"),
    AIM_CLOSER("aim_closer"),
    TRACKING("tracking"),
    LIMIT("limit"),
    MARKERS_CLOSE("markers_close"),
    MARKERS_FAR("markers_far"),
    MARKERS_SHORT("markers_short"),

    MARKERS_OFF("markers_off"),
    CORNERS_OFF("corners_off"),

    MARKERS_RETRY("markers_retry"),
    CORNERS_RETRY("corners_retry"),

    PLAN_HIDDEN("plan_hidden"),

    TAP_TO_MOVE("tap_to_move"),
    MAX_ITEMS("max_items"),
    HEAD_TRACKING("head_tracking"),
    CONTROLLER("controller"),
    DOCK_UNPINNED("dock_unpinned"),
    BREAK("break"),
    PINS_MAX("pins_max"),
    MEASURES_MAX("measures_max"),
    BOUNDARY_CROSS("boundary_cross"),
    BOUNDARY_SMALL("boundary_small"),
    BOUNDARY_LARGE("boundary_large"),
    BOUNDARY_FEW("boundary_few"),
    BOUNDARY_MANY("boundary_many"),
}

enum class DockTool { ADD, SELECT, MEASURE, BOUNDARY, PINS, SUN, SITE, PROBES }

data class QuickMenu(val uid: String, val pose: MenuPose)

enum class QuickAction(val evt: String) {
    TURN("turn"),
    RAISE("raise"),
    LOWER("lower"),
    BRING_HERE("bring_here"),
    DUPLICATE("duplicate"),
    DELETE("delete"),
    CLOSE("close"),
}

data class ItemPicker(val uids: List<String>, val pose: MenuPose)

enum class GardenMenuAction(val evt: String) {
    LEAVE("leave"),
    CLOSE_APP("close_app"),
    BRING_DOCK("bring_dock"),
    HIDE_PLAN("hide_plan"),
    CLOSE("close"),
}

enum class PickAction(val evt: String) { SELECT("select"), MOVE("move"), REMOVE("remove"), CLOSE("close") }

data class GardenState(
    val openFailed: Boolean = false,
    val stageOpen: Boolean = false,
    val hostKind: String = "",
    val hmdKind: String = "",
    val groundOffsetM: Double = 0.0,
    val dockPinned: Boolean = false,
    val notice: NoticeKey? = null,
    val exitReminderPending: Boolean = false,
    val align: AlignState = AlignState(),
    val hasHeadPose: Boolean = false,
    val faded: Set<String> = emptySet(),
    val dockBlockers: Set<String> = emptySet(),
    val fadeManual: Boolean = false,
    val showLabels: Boolean = true,
    val labelScale: Double = 1.0,
    val revealedMarker: MarkerId? = null,
    val dockTool: DockTool = DockTool.ADD,
    val anchorsUnsaved: Boolean = false,
    val breakMinutes: Int? = null,
    val lod: Map<String, LodState> = emptyMap(),
    val lightMode: LightMode = PlatformConfig.LIGHT_MODE,
    val forcePh: Boolean = false,
    val modelsMissing: Set<String> = emptySet(),
    val quickMenu: QuickMenu? = null,
    val itemPicker: ItemPicker? = null,
    val planHidden: Boolean = false,
    val dockFollows: Boolean = false,
    val gardenMenu: MenuPose? = null,
)

class GardenSession(
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val permissions: PermissionGate,
    private val plans: PlanSession,
    private val coordinator: SessionCoordinator,
    private val saver: AutoSaver,
    private val settings: SettingsSession,
    private val anchors: SiteAnchors,
    private val retryOrphans: () -> Unit,
    private val rules: PlanRules,
    private val ground: GroundSession,
    private val cornerLabel: (String) -> String,
    private val links: LinkCoordinator,
    private val catalogs: CatalogSource,
    private val hostFor: () -> GardenHost,
    private val hmdFor: () -> HmdPoseSource,
    private val padFor: () -> PadSource,
) : GestureSink {
    private val _state = MutableStateFlow(GardenState())
    val state: StateFlow<GardenState> = _state.asStateFlow()

    private val _mapUser = MutableStateFlow<UserPose?>(null)

    val mapUser: StateFlow<UserPose?> = _mapUser.asStateFlow()

    val hmd = HmdSample()

    val dock = DockFollow()

    val stepCard = StepCardFollow()

    val motion = MotionState()
    private val recenter = RecenterDetector()
    private val fades = FadePlanner()
    private val lods = LodPlanner()

    private var host: GardenHost? = null
    private var hmdSource: HmdPoseSource? = null
    private var padSource: PadSource? = null
    private val pad = ControllerMap()
    private var lastSource = OpenSource.BUTTON
    private var openRequestedAtMs = 0L
    private var closeReason: CloseReason? = null
    private var minimized = false
    private var restored = false
    private var dockPlaced = false
    private var shownAtFrameMs = NOT_SET
    private var noticeShownAtMs = NOT_SET
    private var revealedAtMs = NOT_SET
    private var paused = false
    private var lastFrameMs = 0L
    private var lastFadeMs = NOT_SET
    private var lastLodMs = NOT_SET
    private var lastMapMs = NOT_SET
    private var lastRefreshMs = NOT_SET
    private var breaksShown = 0
    private var loadJob: Job? = null
    private var reopenJob: Job? = null
    private var dragUid: String? = null
    private var dragSeen = false
    private var dragGrab: Vec2? = null
    private var dragFollowLogged = false

    private var headChecked = false
    private var dragInput = PressInput.RAY

    private var dragApplied = false
    private val slop = DragSlop()
    private val rewind = ReleaseRewind()

    private val dockDrag = DockDrag()

    private var twistUid: String? = null
    private var twistDeg = 0.0

    private var handDragMode = GardenConfig.HAND_DRAG_MODE
    private var handDragScale = GardenConfig.HAND_DRAG_SCALE
    private var pendingBuy: PendingBuy? = null
    private val plannerStarted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _toolChosen = MutableSharedFlow<DockTool>(extraBufferCapacity = TOUR_EVENT_BUFFER)
    private val _dockShown = MutableSharedFlow<Unit>(extraBufferCapacity = TOUR_EVENT_BUFFER)

    val toolChosen: SharedFlow<DockTool> = _toolChosen.asSharedFlow()

    val dockShown: SharedFlow<Unit> = _dockShown.asSharedFlow()

    private class PendingBuy(val type: CatalogItem, val index: Int)

    var dockBusy = false

    var reduceMotion = false
        private set

    var dockPanelWidthDp = 0f

    var stageDpPerM = 0f

    init {
        scope.launch {
            settings.state.collect { current ->
                reduceMotion = current.reduceMotion
                _state.update {
                    it.copy(showLabels = current.showLabels, labelScale = current.labelScale.factor, dockFollows = current.dockFollow)
                }
            }
        }
        scope.launch { _state.map { it.align.transform }.distinctUntilChanged().collect(ground::setTransform) }
    }

    fun goToGarden(source: OpenSource) = openGarden(source)

    fun openGarden(source: OpenSource) {
        if (_state.value.stageOpen) {
            reopenBackgrounded(source)
            return
        }
        lastSource = source
        val chosen = hostFor()
        host = chosen
        _state.update { it.copy(openFailed = false, hostKind = chosen.kind) }
        GaiaLog.evt("garden_host", "host" to chosen.kind)
        scope.launch {
            plans.state.first { it.ready }
            permissions.requestForGarden()
            openRequestedAtMs = clock.elapsedMs()
            GaiaLog.evt("garden_open_requested", "source" to source.evt)
            chosen.open(this@GardenSession) { reason ->
                GaiaLog.evt("stage_open_failed", "reason" to reason)
                _state.update { it.copy(openFailed = true) }
            }
        }
    }

    private fun reopenBackgrounded(source: OpenSource) {
        if (!paused) {
            GaiaLog.evt("intent_ignored", "reason" to "stage_open")
            return
        }
        if (reopenJob?.isActive == true) return
        GaiaLog.evt("stage_reopen", "from" to "background")
        reopenJob =
            scope.launch {
                leaveGarden(CloseReason.REOPEN)
                withTimeoutOrNull(CLOSE_WAIT_MS) { _state.first { !it.stageOpen } }
                if (!_state.value.stageOpen) {
                    goToGarden(source)
                    return@launch
                }
                GaiaLog.evt("stage_reopen_failed", "reason" to "close_timeout")
                host?.open(this@GardenSession) { reason ->
                    GaiaLog.evt("stage_open_failed", "reason" to reason)
                    _state.update { it.copy(openFailed = true) }
                }
            }
    }

    fun retryOpen() = openGarden(lastSource)

    fun onOpenFailureShown() = _state.update { it.copy(openFailed = false) }

    fun leaveGarden(reason: CloseReason) {
        if (!_state.value.stageOpen) return
        closeReason = reason
        restoreWindow("before_close")
        host?.close(this)
    }

    suspend fun closeForPlanChange() {
        leaveGarden(CloseReason.PLAN)
        withTimeoutOrNull(CLOSE_WAIT_MS) { _state.first { !it.stageOpen } }
    }

    fun onGardenShown() {
        GaiaLog.evt("stage_opened", "style" to "mixed", "ms" to clock.elapsedMs() - openRequestedAtMs)
        dockPlaced = false
        shownAtFrameMs = NOT_SET
        paused = false
        closeReason = null
        restored = false
        lastFadeMs = NOT_SET
        lastLodMs = NOT_SET
        lastMapMs = NOT_SET
        lastRefreshMs = NOT_SET
        breaksShown = 0
        dragUid = null
        dragSeen = false
        dockDrag.cancel()
        twistUid = null
        headChecked = false
        motion.reset()
        recenter.reset()
        fades.reset()
        lods.reset()
        startHmd(hmdFor())
        startPad(padFor())
        dock.reset()
        stepCard.reset()
        _state.update {
            it.copy(
                stageOpen = true,
                groundOffsetM = 0.0,
                dockPinned = false,
                notice = null,
                align = AlignState(loadToken = it.align.loadToken),
                faded = emptySet(),
                dockBlockers = emptySet(),
                revealedMarker = null,
                anchorsUnsaved = !anchors.available,
                breakMinutes = null,
                dockTool = DockTool.ADD,
                lod = emptyMap(),
                quickMenu = null,
                itemPicker = null,
                planHidden = false,
                gardenMenu = null,
            )
        }
        _mapUser.value = null
        GaiaLog.evt("ground_set", "y" to 0.0, "source" to "system")
        val ok = host?.minimizeWindow() ?: false
        minimized = ok
        GaiaLog.evt("window_minimized", "ok" to ok)
        anchors.start()
        ground.start()
        retryOrphans()
        runAlign(AlignEvent.Start(anchors.available))
    }

    fun onSceneReady(tris: Int, items: Int) {
        GaiaLog.evt("garden_ready", "ms" to clock.elapsedMs() - openRequestedAtMs, "tris" to tris, "items" to items)
    }

    fun onGardenGone() {
        if (!_state.value.stageOpen) return
        val reason = closeReason ?: CloseReason.SYSTEM
        closeReason = null
        cancelGestures()
        edit(EditorIntent.DiscardWalk)
        if (plans.state.value.editor.mode != EditorMode.Idle) edit(EditorIntent.Cancel)
        hmdSource?.stop()
        hmdSource = null
        padSource?.stop()
        padSource = null
        loadJob?.cancel()
        anchors.stop()
        ground.stop()
        GaiaLog.evt("stage_closed", "reason" to reason.evt)
        if (minimized && !restored) restoreWindow("after_close")
        val closingApp = reason == CloseReason.CLOSE_APP
        _state.update {
            it.copy(
                stageOpen = false,
                notice = null,
                exitReminderPending = !closingApp,
                faded = emptySet(),
                dockBlockers = emptySet(),
                gardenMenu = null,
            )
        }
        noticeShownAtMs = NOT_SET
        val closing = host
        scope.launch {
            saver.flush()
            if (closingApp) closing?.closeApp()
        }
        openPendingBuy()
    }

    fun onExitReminderShown() = _state.update { it.copy(exitReminderPending = false) }

    fun onBackground() {
        dockBusy = false
        paused = true
        cancelGestures()
        scope.launch { saver.flush() }
    }

    fun onForeground() {
        val resuming = paused
        paused = false
        recenter.reset()
        if (resuming && _state.value.stageOpen) {
            headChecked = false
            runAlign(AlignEvent.Rebase(REBASE_RESUME, anchors.available))
        }
    }

    fun onPlannerForeground() {
        plannerStarted.tryEmit(Unit)
    }

    fun groundUp() = runAlign(AlignEvent.GroundUp)

    fun groundDown() = runAlign(AlignEvent.GroundDown)

    fun groundOk() = runAlign(AlignEvent.GroundOk)

    fun groundCheckAgain() = runAlign(AlignEvent.GroundCheckAgain)

    fun here() {
        val step = _state.value.align.step
        if (step is AlignStep.PinchA || step is AlignStep.PinchB) {
            userGround()?.let { runAlign(AlignEvent.Here(it)) }
        } else {
            edit(EditorIntent.PlaceHere)
        }
    }

    fun alignBack() = runAlign(AlignEvent.Back)

    fun alignCancel() = runAlign(AlignEvent.Cancel)

    fun pinchInstead() = runAlign(AlignEvent.PinchInstead)

    fun realignMarkers() {
        endEditing()
        runAlign(AlignEvent.RealignMarkers)
    }

    fun changeMarkers() {
        endEditing()
        runAlign(AlignEvent.ChangeMarkers)
    }

    fun realignCorners() {
        endEditing()
        runAlign(AlignEvent.RealignCorners)
    }

    fun fitBoundary() {
        endEditing()
        runAlign(AlignEvent.FitBoundary)
    }

    private fun endEditing() {
        val mode = plans.state.value.editor.mode
        if (mode != EditorMode.Idle && mode !is EditorMode.Walking) edit(EditorIntent.Cancel)
    }

    fun pickCorners(i: Int, j: Int) = runAlign(AlignEvent.PickCorners(i, j))

    fun sideUpdate() = runAlign(AlignEvent.SideUpdate)

    fun sideKeep() = runAlign(AlignEvent.SideKeep)

    fun chooseLabel(marker: MarkerId, label: String) = runAlign(AlignEvent.Label(marker, label))

    fun debugAlignSkip() = runAlign(AlignEvent.DebugSkip)

    fun debugAlignIdentity() = runAlign(AlignEvent.DebugIdentity)

    fun debugBreakNow() = remindBreak(settings.state.value.breakMinutes.takeIf { it > 0 } ?: SafetyConfig.BREAK_DEFAULT_MIN)

    private fun runAlign(event: AlignEvent) {
        val result = AlignmentFlow.reduce(_state.value.align, event, plans.state.value.plan, clock.epochMs(), cornerLabel)
        result.events.forEach(GaiaLog::emit)
        result.actions.forEach { coordinator.apply(it) }
        _state.update { it.copy(align = result.state, groundOffsetM = result.state.groundY) }
        if (result.state.step != AlignStep.Aligned) {
            closeItemPicker("align")
            closeQuickMenu("align")
        }
        result.notices.forEach { showNotice(noticeFor(it)) }
        result.anchors?.let(::runAnchors)
        startToolMode()
    }

    private fun runAnchors(request: AnchorRequest) {
        val planId = plans.state.value.plan.id
        val transform = _state.value.align.transform
        when (request) {
            is AnchorRequest.Load -> {
                loadJob?.cancel()
                loadJob =
                    scope.launch {
                        val found = anchors.load(request.ids)
                        runAlign(AlignEvent.AnchorsLoaded(request.token, found.poses, found.reason))
                    }
            }
            is AnchorRequest.ReplaceBoth ->
                if (transform != null) {
                    scope.launch { setAnchorsSaved(anchors.replaceBoth(planId, transform, request.old)) }
                }
            is AnchorRequest.CreateMissing ->
                if (transform != null) {
                    scope.launch { setAnchorsSaved(anchors.createMissing(planId, transform, request.marker)) }
                }
        }
    }

    private fun setAnchorsSaved(saved: Boolean) = _state.update { it.copy(anchorsUnsaved = !saved) }

    private fun noticeFor(notice: AlignNotice): NoticeKey =
        when (notice) {
            AlignNotice.AIM_CLOSER -> NoticeKey.AIM_CLOSER
            AlignNotice.MARKERS_CLOSE -> NoticeKey.MARKERS_CLOSE
            AlignNotice.MARKERS_FAR -> NoticeKey.MARKERS_FAR
            AlignNotice.MARKERS_SHORT -> NoticeKey.MARKERS_SHORT
            AlignNotice.MARKERS_OFF -> NoticeKey.MARKERS_OFF
            AlignNotice.MARKERS_RETRY -> NoticeKey.MARKERS_RETRY
            AlignNotice.CORNERS_OFF -> NoticeKey.CORNERS_OFF
            AlignNotice.CORNERS_RETRY -> NoticeKey.CORNERS_RETRY
            AlignNotice.BOUNDARY_CROSS -> NoticeKey.BOUNDARY_CROSS
            AlignNotice.BOUNDARY_SMALL -> NoticeKey.BOUNDARY_SMALL
            AlignNotice.BOUNDARY_LARGE -> NoticeKey.BOUNDARY_LARGE
        }

    fun arm(typeId: String) = edit(EditorIntent.Arm(typeId))

    fun cancel() = edit(EditorIntent.Cancel)

    fun setKeepPlacing(on: Boolean) = edit(EditorIntent.SetKeepPlacing(on))

    fun beginMove() = edit(EditorIntent.BeginMove)

    fun bringHere() = edit(EditorIntent.BringHere)

    fun nudge(dir: NudgeDir) = edit(EditorIntent.NudgeBy(dir))

    fun rotate(deltaDeg: Double) = edit(EditorIntent.Rotate(deltaDeg))

    fun raise(up: Boolean) = edit(EditorIntent.Raise(up))

    fun duplicate() = edit(EditorIntent.Duplicate)

    fun delete() = edit(EditorIntent.Delete)

    fun undo() = coordinator.undo()

    fun redo() = coordinator.redo()

    fun squareToEdge() = edit(EditorIntent.SquareEdge)

    fun beginWalk() = edit(EditorIntent.BeginWalk)

    fun cornerAtFeet() = edit(EditorIntent.CornerAtFeet)

    fun undoCorner() = edit(EditorIntent.UndoCorner)

    fun finishWalk() = edit(EditorIntent.FinishWalk)

    fun discardWalk() = edit(EditorIntent.DiscardWalk)

    fun selectEdge(edge: Int) = edit(EditorIntent.SelectEdge(edge))

    fun typeEdgeLength(edge: Int, length: Double) = edit(EditorIntent.SetEdgeLength(edge, length))

    fun fenceEdge(edge: Int) = edit(EditorIntent.FenceEdge(edge))

    fun beginMoveCorner() = edit(EditorIntent.BeginMoveCorner)

    fun deleteCorner() = edit(EditorIntent.DeleteCorner)

    fun measureFromFeet() = edit(EditorIntent.MeasureFromFeet)

    fun clearMeasures() = edit(EditorIntent.ClearMeasures)

    fun choosePin(kind: PinKind) = edit(EditorIntent.ChoosePin(kind))

    fun selectPin(uid: String) = edit(EditorIntent.SelectPin(uid))

    fun renamePin(uid: String, label: String) = edit(EditorIntent.RenamePin(uid, label))

    fun deletePin(uid: String) = edit(EditorIntent.DeletePin(uid))

    private fun edit(intent: EditorIntent) {
        val outcome = coordinator.edit(intent, canEdit(), userPose(), !_state.value.align.stale)
        when (outcome.notice) {
            EditorNotice.TOO_FAR -> showNotice(NoticeKey.TOO_FAR)
            EditorNotice.WALK_CLOSER -> showNotice(NoticeKey.WALK_CLOSER)
            EditorNotice.TOO_MANY_CORNERS -> showNotice(NoticeKey.BOUNDARY_MANY)
            null -> Unit
        }
        when (outcome.rejection) {
            Rejection.MAX_ITEMS -> showNotice(NoticeKey.MAX_ITEMS)
            Rejection.DY_RANGE, Rejection.OUT_OF_RANGE -> showNotice(NoticeKey.LIMIT)
            Rejection.MAX_PINS -> showNotice(NoticeKey.PINS_MAX)
            Rejection.MAX_MEASUREMENTS -> showNotice(NoticeKey.MEASURES_MAX)
            Rejection.BOUNDARY_SELF_INTERSECTS -> showNotice(NoticeKey.BOUNDARY_CROSS)
            Rejection.BOUNDARY_TOO_SMALL -> showNotice(NoticeKey.BOUNDARY_SMALL)
            Rejection.BOUNDARY_TOO_LARGE -> showNotice(NoticeKey.BOUNDARY_LARGE)
            Rejection.BOUNDARY_TOO_FEW -> showNotice(NoticeKey.BOUNDARY_FEW)
            Rejection.BOUNDARY_TOO_MANY -> showNotice(NoticeKey.BOUNDARY_MANY)
            else -> Unit
        }
    }

    fun canEdit(): Boolean {
        val garden = _state.value
        return !garden.stageOpen || AlignmentFlow.canEdit(garden.align, plans.state.value.plan)
    }

    fun userGround(): Vec2? = if (hasFreshPose()) Vec2(hmd.x, hmd.z) else null

    fun userPose(): UserPose? {
        val transform = _state.value.align.transform ?: return null
        val ground = userGround() ?: return null
        return UserPose(AlignMath.toPlan(transform, ground), AlignMath.toPlanHeading(hmd.headingDeg, transform.psiDeg))
    }

    private fun hasFreshPose(): Boolean = hmd.valid && lastFrameMs - hmd.tMs <= GardenConfig.HMD_STALE_MS

    private fun leftTriggerRay(input: PressInput): Boolean {
        if (input != PressInput.RAY || padSource?.leftTriggerLast() != true) return false
        GaiaLog.evt("intent_ignored", "reason" to "left_trigger")
        return true
    }

    override fun onPressDown() {
        dragApplied = false
    }

    override fun onTap(sample: TapSample) {
        if (sample.kind != TapSample.KIND_DEBUG && leftTriggerRay(sample.input)) return
        _state.value.quickMenu?.let { menu -> if ((sample.target as? TapTarget.Item)?.uid != menu.uid) closeQuickMenu("tap") }
        closeItemPicker("tap")
        closeGardenMenu("tap")
        if (sample.target is TapTarget.Item && dragApplied) {
            GaiaLog.evt("intent_ignored", "reason" to "dragged")
            return
        }
        if (hiddenEditing(sample.target)) return
        when (val target = sample.target) {
            TapTarget.Ground -> onGroundHit(sample)
            is TapTarget.Item -> onItemHit(target.uid, sample.stage, sample.input)
            is TapTarget.Marker -> onMarkerHit(target.id)
            is TapTarget.Corner -> onAligned { edit(EditorIntent.CornerTap(target.index)) }
            is TapTarget.Post -> onAligned { edit(EditorIntent.PostTap(target.edge)) }
            is TapTarget.Pin -> onAligned { edit(EditorIntent.PinTap(target.uid)) }
            TapTarget.DockBar -> Unit
        }
    }

    private fun hiddenEditing(target: TapTarget): Boolean {
        if (!_state.value.planHidden || target == TapTarget.DockBar) return false
        if (target == TapTarget.Ground && _state.value.align.step != AlignStep.Aligned) return false
        GaiaLog.evt("intent_ignored", "reason" to "hidden")
        showNotice(NoticeKey.PLAN_HIDDEN)
        return true
    }

    private fun onAligned(action: () -> Unit) {
        if (_state.value.align.step == AlignStep.Aligned) action() else GaiaLog.evt("intent_ignored", "reason" to "not_aligned")
    }

    private fun onGroundHit(sample: TapSample) {
        val stage = sample.stage
        if (stage == null) {
            GaiaLog.evt("intent_ignored", "reason" to "no_hit")
            return
        }
        val at = Vec2(stage.x, stage.z)
        val align = _state.value.align
        when (align.step) {
            is AlignStep.PinchA, is AlignStep.PinchB -> {
                val user = userGround()
                GaiaLog.evt("align_pinch", "input" to sample.input.evt, "kind" to sample.kind, "dist" to user?.distanceTo(at))
                runAlign(AlignEvent.Pinch(at, user))
            }
            AlignStep.Aligned -> align.transform?.let { transform ->
                val p = AlignMath.toPlan(transform, at)
                val idle = plans.state.value.editor.mode == EditorMode.Idle
                edit(EditorIntent.GroundTap(p))
                if (idle) openItemPicker(p, at, hit = null, radius = PickConfig.GROUND_RADIUS_M, input = sample.input)
            }
            else -> GaiaLog.evt("intent_ignored", "reason" to "not_aligned")
        }
    }

    private fun onItemHit(uid: String, stage: Vec3?, input: PressInput) {
        val align = _state.value.align
        val transform = align.transform
        if (align.step != AlignStep.Aligned || transform == null) {
            GaiaLog.evt("intent_ignored", "reason" to "not_aligned")
            return
        }
        val hit = stage?.let { AlignMath.toPlan(transform, Vec2(it.x, it.z)) }
        edit(EditorIntent.ItemTap(uid, hit))
        val editor = plans.state.value.editor
        if (editor.mode != EditorMode.Idle || editor.selectedUid != uid) return
        val at = hit ?: plans.state.value.plan.item(uid)?.position ?: return
        openItemPicker(at, AlignMath.toStage(transform, at), hit = uid, radius = PickConfig.RADIUS_M, input = input)
    }

    private fun openItemPicker(at: Vec2, stage: Vec2, hit: String?, radius: Double, input: PressInput) {
        val catalog = (catalogs.state.value as? CatalogState.Ready)?.catalog ?: return
        val uids = ItemPick.near(plans.state.value.plan.items, catalog, at, hit, radius)
        if (uids.isEmpty()) return
        val pose =
            if (hmd.valid) {
                QuickMenuPlacement.place(hmd.x, hmd.y, hmd.z, hmd.headingDeg, stage.x, stage.z, PickConfig.SIDE_M, PickConfig.DROP_M)
            } else {
                QuickMenuPlacement.place(0.0, NO_POSE_EYE_M, 0.0, NO_POSE_HEADING, stage.x, stage.z, PickConfig.SIDE_M, PickConfig.DROP_M)
            }
        _state.update { it.copy(itemPicker = ItemPicker(uids, pose)) }
        GaiaLog.evt("item_picker_opened", "count" to uids.size, "hit" to (hit != null), "input" to input.evt)
    }

    val shownItemPicker: ItemPicker?
        get() {
            val picker = _state.value.itemPicker ?: return null
            if (_state.value.planHidden || _state.value.quickMenu != null) return null
            return picker.takeIf { plans.state.value.editor.mode == EditorMode.Idle }
        }

    fun pickAction(action: PickAction, uid: String?) {
        val picker = shownItemPicker
        if (picker == null || (action != PickAction.CLOSE && (uid == null || uid !in picker.uids))) {
            closeItemPicker("stale")
            return
        }
        GaiaLog.evt("item_picker_action", "action" to action.evt, "uid" to uid)
        when (action) {
            PickAction.SELECT -> select(uid!!)
            PickAction.MOVE -> {
                if (!select(uid!!)) return
                closeItemPicker("action")
                beginMove()
                if (plans.state.value.editor.mode is EditorMode.Moving) showNotice(NoticeKey.TAP_TO_MOVE)
            }
            PickAction.REMOVE -> {
                if (!select(uid!!)) return
                delete()
                val left = picker.uids.filter { it != uid && plans.state.value.plan.item(it) != null }
                if (left.isEmpty()) closeItemPicker("empty") else _state.update { it.copy(itemPicker = picker.copy(uids = left)) }
            }
            PickAction.CLOSE -> closeItemPicker("button")
        }
    }

    private fun select(uid: String): Boolean {
        if (plans.state.value.editor.selectedUid != uid) edit(EditorIntent.ItemTap(uid, null))
        return plans.state.value.editor.selectedUid == uid
    }

    private fun closeItemPicker(reason: String) {
        if (_state.value.itemPicker == null) return
        _state.update { it.copy(itemPicker = null) }
        GaiaLog.evt("item_picker_closed", "reason" to reason)
    }

    private fun onMarkerHit(id: MarkerId) {
        if (_state.value.align.step != AlignStep.Aligned) return
        val mode = plans.state.value.editor.mode
        if (mode is EditorMode.Measuring) {
            plans.state.value.plan.site.marker(id)?.let { edit(EditorIntent.MarkerTap(Vec2(it.x, it.z))) }
            return
        }
        if (mode != EditorMode.Idle) return
        revealedAtMs = NOT_SET
        _state.update { it.copy(revealedMarker = id) }
    }

    override fun onDragStart() {
        if (dockDrag.active) endDockDrag(cancelled = true, tMs = 0L)
        dragUid = null
        dragSeen = false
        dragGrab = null
        dragFollowLogged = false
        dragInput = PressInput.RAY
        slop.reset()
        rewind.reset()
    }

    override fun onItemPress(uid: String, input: PressInput) {
        if (_state.value.align.step != AlignStep.Aligned || _state.value.planHidden) return
        if (plans.state.value.editor.mode != EditorMode.Idle) return
        if (input == PressInput.RAY && padSource?.leftTriggerLast() == true) return
        edit(EditorIntent.ItemTap(uid, null))
    }

    override fun onDrag(sample: DragSample) {
        if (!dragSeen) {
            dragSeen = true
            dragInput = sample.input
            if (sample.input == PressInput.RAY && padSource?.leftTriggerLast() == true) return
            if (sample.dockBar) {
                startDockDrag(sample)
                return
            }
            val uid = sample.itemUid ?: return
            if (_state.value.planHidden) return
            edit(EditorIntent.DragStart(uid))
            if (plans.state.value.editor.mode is EditorMode.Dragging) {
                dragUid = uid
                closeItemPicker("drag")
            }
        }
        if (dockDrag.active) {
            moveDock(sample)
            return
        }
        val uid = dragUid ?: return
        val transform = _state.value.align.transform ?: return
        val ground = sample.ground
        if (!dragFollowLogged) {
            dragFollowLogged = true
            GaiaLog.evt("drag_input", "input" to dragInput.evt, "follow" to (ground != null), "gain" to dragGain(uid))
        }
        if (dragInput == PressInput.RAY && ground != null) {
            followRay(AlignMath.toPlan(transform, ground))
            dragApplied = true
            return
        }
        if (dragInput != PressInput.RAY && !slop.add(sample.dxM, sample.dyM, sample.dzM)) return
        val delta = AlignMath.rotate(-transform.psiDeg, Vec2(sample.dxM, sample.dzM))
        val gain = dragGain(uid)
        edit(EditorIntent.DragBy(delta.x * gain, delta.z * gain))
        dragApplied = true
        if (dragInput == PressInput.RAY) return
        val live = (plans.state.value.editor.mode as? EditorMode.Dragging)?.live() ?: return
        rewind.record(sample.tMs, live.x, live.z)
    }

    private fun dragGain(uid: String): Double = PlaceMath.inputGain(dragInput, distanceToItem(uid), handDragMode, handDragScale)

    fun setHandDrag(mode: DragMode, scale: Double) {
        handDragMode = mode
        handDragScale = scale
        GaiaLog.evt("hand_drag_mode", "mode" to mode.name.lowercase(), "scale" to scale)
    }

    private fun followRay(rayEnd: Vec2) {
        val mode = plans.state.value.editor.mode as? EditorMode.Dragging ?: return
        val current = mode.live()
        val grab = dragGrab ?: (current - rayEnd).also { dragGrab = it }
        val target = rayEnd + grab
        edit(EditorIntent.DragBy(target.x - current.x, target.z - current.z))
    }

    private fun distanceToItem(uid: String): Double {
        val user = userPose()?.position ?: return 0.0
        return plans.state.value.plan.item(uid)?.position?.distanceTo(user) ?: 0.0
    }

    override fun onDragEnd(cancelled: Boolean, tMs: Long) {
        if (dockDrag.active) {
            endDockDrag(cancelled, tMs)
            return
        }
        if (dragUid == null) return
        dragUid = null
        if (!cancelled && dragInput != PressInput.RAY) rewindRelease(tMs)
        edit(if (cancelled) EditorIntent.Cancel else EditorIntent.DragEnd)
    }

    private fun rewindRelease(endMs: Long) {
        val mode = plans.state.value.editor.mode as? EditorMode.Dragging ?: return
        val back = rewind.at(endMs) ?: return
        val now = mode.live()
        if (back == now) return
        GaiaLog.evt("drag_rewind", "dist" to back.distanceTo(now))
        edit(EditorIntent.DragBy(back.x - now.x, back.z - now.z))
    }

    private fun cancelGestures() {
        if (twistUid != null) onTwistEnd(cancelled = true)
        if (dockDrag.active) endDockDrag(cancelled = true, tMs = 0L)
        if (dragUid != null) onDragEnd(cancelled = true, tMs = 0L)
    }

    private fun startDockDrag(sample: DragSample) {
        if (!hmd.valid) {
            GaiaLog.evt("intent_ignored", "reason" to "no_head")
            return
        }
        dock.beginDrag()
        dockDrag.begin(sample.input, dock.x, dock.y, dock.z, sample.rayFrom, sample.rayDir)
        GaiaLog.evt("dock_drag", "input" to sample.input.evt, "by" to if (dockDrag.byRay) "ray" else "hand")
        moveDock(sample)
    }

    private fun moveDock(sample: DragSample) {
        if (!hmd.valid) return
        if (!dockDrag.move(sample.tMs, sample.dxM, sample.dyM, sample.dzM, sample.rayFrom, sample.rayDir, dock.x, dock.y, dock.z)) return
        dock.dragTo(dockDrag.toX, dockDrag.toY, dockDrag.toZ, hmd.x, hmd.y, hmd.z)
    }

    private fun endDockDrag(cancelled: Boolean, tMs: Long) {
        if (cancelled) {
            dockDrag.cancel()
        } else if (dockDrag.end(tMs) && hmd.valid) {
            dock.dragTo(dockDrag.toX, dockDrag.toY, dockDrag.toZ, hmd.x, hmd.y, hmd.z)
        }
        val event = dock.endDrag() ?: return
        report(event)
        _state.update { it.copy(dockPinned = true) }
    }

    override fun onTwistStart(uid: String, input: PressInput) {
        if (_state.value.align.step != AlignStep.Aligned || _state.value.planHidden || dockDrag.active || twistUid != null) return
        if (dragUid != null) {
            dragUid = null
            edit(EditorIntent.DragEnd)
        }
        edit(EditorIntent.TwistStart(uid))
        if (plans.state.value.editor.mode !is EditorMode.Twisting) return
        twistUid = uid
        twistDeg = 0.0
        GaiaLog.evt("twist_start", "uid" to uid, "input" to input.evt)
    }

    override fun onTwist(deltaDeg: Double) {
        if (twistUid == null) return
        twistDeg += deltaDeg
        edit(EditorIntent.TwistBy(deltaDeg))
    }

    override fun onTwistEnd(cancelled: Boolean) {
        val uid = twistUid ?: return
        twistUid = null
        GaiaLog.evt("twist_end", "uid" to uid, "deg" to twistDeg, "cancelled" to cancelled)
        edit(if (cancelled) EditorIntent.Cancel else EditorIntent.TwistEnd)
    }

    override fun onItemLongPress(uid: String, input: PressInput): Boolean {
        if (_state.value.align.step != AlignStep.Aligned || _state.value.planHidden || dockDrag.active || twistUid != null) return false
        when (val mode = plans.state.value.editor.mode) {
            EditorMode.Idle -> Unit
            is EditorMode.Dragging -> {
                if (mode.uid != uid) return false
                if (dragInput != PressInput.RAY && slop.passed) return false
                if (hypot(mode.dx, mode.dz) > GardenConfig.LONG_PRESS_RAY_MOVE_M) return false
                dragUid = null
                edit(EditorIntent.DragBy(-mode.dx, -mode.dz))
                edit(EditorIntent.DragEnd)
            }
            else -> return false
        }
        if (plans.state.value.editor.selectedUid != uid) edit(EditorIntent.ItemTap(uid, null))
        if (plans.state.value.editor.selectedUid != uid) return false
        return openQuickMenu(uid, input)
    }

    private fun openQuickMenu(uid: String, input: PressInput): Boolean {
        val transform = _state.value.align.transform ?: return false
        val item = plans.state.value.plan.item(uid) ?: return false
        val at = AlignMath.toStage(transform, item.position)
        val pose =
            if (hmd.valid) {
                QuickMenuPlacement.place(hmd.x, hmd.y, hmd.z, hmd.headingDeg, at.x, at.z)
            } else {
                QuickMenuPlacement.place(0.0, NO_POSE_EYE_M, 0.0, NO_POSE_HEADING, at.x, at.z)
            }
        closeItemPicker("quick_menu")
        _state.update { it.copy(quickMenu = QuickMenu(uid, pose)) }
        GaiaLog.evt("quick_menu_opened", "uid" to uid, "input" to input.evt)
        return true
    }

    override fun onGroundLongPress(input: PressInput): Boolean {
        if (dockDrag.active || twistUid != null || dragUid != null) return false
        GaiaLog.evt("ground_long_press", "input" to input.evt)
        return openGardenMenu(input.evt)
    }

    fun openGardenMenu(source: String): Boolean {
        if (!_state.value.stageOpen) return false
        val pose =
            if (hmd.valid) {
                GardenMenuPlacement.place(hmd.x, hmd.y, hmd.z, hmd.headingDeg)
            } else {
                GardenMenuPlacement.place(0.0, NO_POSE_EYE_M, 0.0, NO_POSE_HEADING)
            }
        closeItemPicker("garden_menu")
        closeQuickMenu("garden_menu")
        _state.update { it.copy(gardenMenu = pose) }
        GaiaLog.evt("garden_menu_opened", "input" to source)
        return true
    }

    fun gardenMenuAction(action: GardenMenuAction) {
        if (_state.value.gardenMenu == null) {
            GaiaLog.evt("intent_ignored", "reason" to "no_garden_menu")
            return
        }
        GaiaLog.evt("garden_menu_action", "action" to action.evt)
        closeGardenMenu("action")
        when (action) {
            GardenMenuAction.LEAVE -> leaveGarden(CloseReason.USER)
            GardenMenuAction.CLOSE_APP -> closeApp()
            GardenMenuAction.BRING_DOCK -> bringDock()
            GardenMenuAction.HIDE_PLAN -> togglePlanHidden()
            GardenMenuAction.CLOSE -> Unit
        }
    }

    private fun closeGardenMenu(reason: String) {
        if (_state.value.gardenMenu == null) return
        _state.update { it.copy(gardenMenu = null) }
        GaiaLog.evt("garden_menu_closed", "reason" to reason)
    }

    fun closeApp() {
        if (!_state.value.stageOpen) return
        GaiaLog.evt("app_close_requested", "from" to "garden")
        leaveGarden(CloseReason.CLOSE_APP)
    }

    val shownQuickMenu: QuickMenu?
        get() {
            val menu = _state.value.quickMenu ?: return null
            val editor = plans.state.value.editor
            return menu.takeIf { editor.selectedUid == it.uid && editor.mode == EditorMode.Idle }
        }

    fun quickAction(action: QuickAction) {
        val menu = shownQuickMenu
        if (menu == null) {
            closeQuickMenu("stale")
            return
        }
        GaiaLog.evt("quick_menu_action", "action" to action.evt, "uid" to menu.uid)
        when (action) {
            QuickAction.TURN -> rotate(EditorConfig.ROTATE_LARGE_DEG)
            QuickAction.RAISE -> raise(true)
            QuickAction.LOWER -> raise(false)
            QuickAction.BRING_HERE -> {
                bringHere()
                closeQuickMenu("action")
            }
            QuickAction.DUPLICATE -> {
                duplicate()
                closeQuickMenu("action")
            }
            QuickAction.DELETE -> {
                delete()
                closeQuickMenu("action")
            }
            QuickAction.CLOSE -> closeQuickMenu("button")
        }
    }

    private fun closeQuickMenu(reason: String) {
        if (_state.value.quickMenu == null) return
        _state.update { it.copy(quickMenu = null) }
        GaiaLog.evt("quick_menu_closed", "reason" to reason)
    }

    fun faceDock() {
        if (!hmd.valid) {
            showNotice(NoticeKey.HEAD_TRACKING)
            return
        }
        if (dockDrag.active) return
        report(dock.faceHead(hmd.x, hmd.z, reduceMotion))
    }

    fun setDockPinned(on: Boolean) {
        dock.setPinned(on)
        _state.update { it.copy(dockPinned = on) }
    }

    fun bringDock() {
        if (!hmd.valid) {
            showNotice(NoticeKey.HEAD_TRACKING)
            return
        }
        if (dockDrag.active) return
        dock.bringHere(hmd.x, hmd.y, hmd.z, hmd.headingDeg, reduceMotion)?.let(::report)
    }

    fun setPlanHidden(on: Boolean) {
        if (!_state.value.stageOpen || _state.value.planHidden == on) return
        if (on) {
            cancelGestures()
            closeGardenMenu("hidden")
            closeItemPicker("hidden")
            closeQuickMenu("hidden")
            if (plans.state.value.editor.mode !is EditorMode.Walking) endEditing()
        }
        _state.update { it.copy(planHidden = on) }
        GaiaLog.evt("plan_hidden", "on" to on)
        if (on) showNotice(NoticeKey.PLAN_HIDDEN)
    }

    fun togglePlanHidden() = setPlanHidden(!_state.value.planHidden)

    fun bringStepCard() {
        if (!hmd.valid) {
            showNotice(NoticeKey.HEAD_TRACKING)
            return
        }
        stepCard.place(hmd.x, hmd.y, hmd.z, hmd.headingDeg)
        GaiaLog.evt("step_card_moved", "reason" to "asked")
    }

    val settingUp: Boolean
        get() {
            val garden = _state.value
            return garden.stageOpen && garden.align.step != AlignStep.NotStarted && !AlignmentFlow.canEdit(garden.align, plans.state.value.plan)
        }

    fun faceNorth() {
        val user = userPose()
        if (user == null) {
            showNotice(NoticeKey.HEAD_TRACKING)
            return
        }
        coordinator.apply(PlanAction.SetNorth(North.faced(user.headingDeg), NorthSource.FACED))
    }

    fun setLocation(location: GeoPoint) {
        coordinator.apply(PlanAction.SetLocation(location))
    }

    private fun setSun(edit: (SunSettings) -> SunSettings) {
        val current = plans.state.value.plan.sun
        val next = edit(current)
        if (next != current) coordinator.apply(PlanAction.SetSun(next))
    }

    fun setSunMode(mode: SunMode) = setSun { it.copy(mode = mode) }

    fun setSunMinute(minute: Int) = setSun { it.copy(minuteOfDay = SunClock.sliderMinute(minute.toDouble())) }

    fun setSunDate(date: LocalDate?) = setSun { it.copy(date = date) }

    fun setSunShadows(on: Boolean) = setSun { it.copy(shadows = on) }

    fun setLightMode(mode: LightMode) {
        _state.update { it.copy(lightMode = mode) }
        GaiaLog.evt("light_mode", "mode" to mode.name.lowercase())
    }

    fun setForcePh(on: Boolean) = _state.update { it.copy(forcePh = on) }

    fun setModelMissing(id: String?) = _state.update { it.copy(modelsMissing = if (id == null) emptySet() else it.modelsMissing + id) }

    fun setFadeManual(on: Boolean) {
        _state.update { it.copy(fadeManual = on) }
        lastFadeMs = NOT_SET
    }

    fun setShowLabels(on: Boolean) = settings.setShowLabels(on)

    fun setDockTool(tool: DockTool) = _state.update { it.copy(dockTool = tool) }

    fun chooseTool(next: DockTool) {
        val mode = plans.state.value.editor.mode
        if (mode is EditorMode.Walking && next != DockTool.BOUNDARY && next != DockTool.SITE) {
            GaiaLog.evt("intent_ignored", "reason" to "walking")
            return
        }
        val ends =
            when (mode) {
                is EditorMode.Armed -> next != DockTool.ADD
                is EditorMode.Measuring -> next != DockTool.MEASURE
                is EditorMode.Pinning -> next != DockTool.PINS
                is EditorMode.MovingCorner -> next != DockTool.BOUNDARY
                else -> false
            }
        if (ends) edit(EditorIntent.EndTool)
        if (next != DockTool.SELECT) closeItemPicker("tool")
        setDockTool(next)
        startToolMode()
        _toolChosen.tryEmit(next)
    }

    private fun startToolMode() {
        val stageOpen = _state.value.stageOpen
        if (stageOpen && _state.value.dockTool == DockTool.MEASURE && canEdit() && plans.state.value.editor.mode == EditorMode.Idle) {
            edit(EditorIntent.BeginMeasure)
        }
    }

    fun buyFromDock(index: Int) {
        val type = selectedType() ?: return
        if (PlatformConfig.BUY_FROM_STAGE == BuyFromStage.DIRECT) {
            links.open(type, index)
            return
        }
        GaiaLog.evt("buy_leave_garden", "type" to type.id, "idx" to index + 1)
        pendingBuy = PendingBuy(type, index)
        leaveGarden(CloseReason.BUY)
    }

    fun buyFromWindow(index: Int) {
        selectedType()?.let { links.open(it, index) }
    }

    private fun selectedType(): CatalogItem? {
        val state = plans.state.value
        val item = state.editor.selectedUid?.let(state.plan::item) ?: return null
        return (catalogs.state.value as? CatalogState.Ready)?.catalog?.get(item.typeId)
    }

    private fun openPendingBuy() {
        val buy = pendingBuy ?: return
        pendingBuy = null
        scope.launch {
            withTimeoutOrNull(LinkConfig.RESTORE_WAIT_MS) { plannerStarted.first() }
            links.open(buy.type, buy.index)
        }
    }

    fun onHmdSourceChanged() {
        if (_state.value.stageOpen) startHmd(hmdFor())
    }

    private fun startPad(source: PadSource) {
        padSource?.stop()
        pad.reset()
        padSource = if (source.start()) source else null
    }

    private fun updatePad(nowMs: Long) {
        val source = padSource ?: return
        val commands = source.commands(pad, nowMs)
        for (i in commands.indices) runPad(commands[i])
    }

    fun runPad(command: PadCommand) {
        if (!_state.value.stageOpen) return
        GaiaLog.evt("pad_command", "cmd" to command.evt)
        val step = _state.value.align.step
        val editor = plans.state.value.editor
        if (command == PadCommand.HIDE_PLAN) {
            togglePlanHidden()
            return
        }
        if (command == PadCommand.CALL_DOCK) {
            bringDock()
            return
        }
        if (_state.value.planHidden && step == AlignStep.Aligned) {
            GaiaLog.evt("intent_ignored", "reason" to "hidden")
            showNotice(NoticeKey.PLAN_HIDDEN)
            return
        }
        when (command) {
            PadCommand.UNDO -> undo()
            PadCommand.REDO -> redo()
            PadCommand.CANCEL ->
                if (step is AlignStep.PinchA || step is AlignStep.PinchB || step is AlignStep.Labels) alignBack() else cancel()
            PadCommand.PRIMARY ->
                when {
                    editor.mode is EditorMode.Armed -> edit(EditorIntent.PlaceHere)
                    editor.selectedUid != null -> beginMove()
                    else -> GaiaLog.evt("intent_ignored", "reason" to "no_selection")
                }
            else -> {
                if (editor.selectedUid == null) {
                    GaiaLog.evt("intent_ignored", "reason" to "no_selection")
                    return
                }
                itemCommand(command)
            }
        }
    }

    private fun itemCommand(command: PadCommand) {
        when (command) {
            PadCommand.TURN_LEFT -> rotate(-EditorConfig.ROTATE_SMALL_DEG)
            PadCommand.TURN_RIGHT -> rotate(EditorConfig.ROTATE_SMALL_DEG)
            PadCommand.TURN_QUARTER -> rotate(EditorConfig.ROTATE_LARGE_DEG)
            PadCommand.RAISE -> raise(true)
            PadCommand.LOWER -> raise(false)
            PadCommand.NUDGE_FORWARD -> nudge(NudgeDir.FORWARD)
            PadCommand.NUDGE_BACK -> nudge(NudgeDir.BACK)
            PadCommand.NUDGE_LEFT -> nudge(NudgeDir.LEFT)
            PadCommand.NUDGE_RIGHT -> nudge(NudgeDir.RIGHT)
            PadCommand.DUPLICATE -> duplicate()
            PadCommand.DELETE -> delete()
            PadCommand.BRING_HERE -> bringHere()
            else -> Unit
        }
    }

    private fun startHmd(source: HmdPoseSource) {
        val previous = hmdSource
        val space = previous?.space
        previous?.stop()
        source.space = space ?: source.space
        val ok = source.start()
        hmdSource = source
        hmd.invalidate(0L)
        recenter.reset()
        _state.update { it.copy(hmdKind = source.kind) }
        GaiaLog.evt("hmd_pose_source", "source" to source.kind, "ok" to ok)
    }

    fun setPoseSpace(space: Entity?) {
        hmdSource?.space = space
        anchors.setSpace(space)
        ground.setSpace(space)
    }

    fun showNotice(key: NoticeKey) {
        GaiaLog.evt("notice", "key" to key.key)
        noticeShownAtMs = NOT_SET
        _state.update { it.copy(notice = key) }
    }

    fun onFrame(nowMs: Long) {
        if (paused || !_state.value.stageOpen) return
        lastFrameMs = nowMs
        if (shownAtFrameMs == NOT_SET) shownAtFrameMs = nowMs
        val source = hmdSource
        if (source == null) hmd.invalidate(nowMs) else source.sample(hmd, nowMs)
        if (hmd.valid != _state.value.hasHeadPose) _state.update { it.copy(hasHeadPose = hmd.valid) }
        if (hmd.valid) {
            motion.update(nowMs, hmd.x, hmd.z)
            if (recenter.update(nowMs, hmd.x, hmd.y, hmd.z, hmd.headingDeg)) {
                GaiaLog.evt("recenter_detected", "dpos" to recenter.dposM, "dyaw" to recenter.dyawDeg)
                headChecked = false
                runAlign(AlignEvent.Rebase(REBASE_RECENTER, anchors.available))
            }
            if (!headChecked) {
                headChecked = true
                runAlign(AlignEvent.HeadHeight(hmd.y))
            }
        }
        updateDock(nowMs)
        updateStepCard(nowMs)
        updatePad(nowMs)
        expireNotice(nowMs)
        expireRevealedMarker(nowMs)
        updateFades(nowMs)
        updateLod(nowMs)
        updateMapUser(nowMs)
        updateBreak(nowMs)
        refreshAnchors(nowMs)
    }

    private fun updateBreak(nowMs: Long) {
        val minutes = settings.state.value.breakMinutes
        val due = SafetySchedule.breaksDue(nowMs - shownAtFrameMs, minutes)
        if (due <= breaksShown) return
        breaksShown = due
        remindBreak(due * minutes)
    }

    private fun remindBreak(minutes: Int) {
        GaiaLog.evt("break_reminder", "minutes" to minutes)
        _state.update { it.copy(breakMinutes = minutes) }
        showNotice(NoticeKey.BREAK)
    }

    private fun refreshAnchors(nowMs: Long) {
        if (!PlatformConfig.ANCHOR_TRANSFORM_LIVE) return
        val align = _state.value.align
        if (align.step != AlignStep.Aligned || align.source != AlignSource.ANCHORS) return
        if (lastRefreshMs != NOT_SET && nowMs - lastRefreshMs < AlignConfig.ANCHOR_REFRESH_MS) return
        lastRefreshMs = nowMs
        val ids = plans.state.value.plan.site.markers.mapNotNull { marker -> marker.anchorId?.let { marker.id to it } }.toMap()
        runAlign(AlignEvent.Refresh(anchors.poses(ids)))
    }

    private fun updateDock(nowMs: Long) {
        if (!dockPlaced) {
            when {
                hmd.valid -> report(dock.place(hmd.x, hmd.y, hmd.z, hmd.headingDeg))
                nowMs - shownAtFrameMs >= HEAD_POSE_WAIT_MS -> {
                    report(dock.place(0.0, NO_POSE_EYE_M, 0.0, NO_POSE_HEADING))
                    showNotice(NoticeKey.HEAD_TRACKING)
                }
                else -> return
            }
            dockPlaced = true
            _dockShown.tryEmit(Unit)
            return
        }
        if (!hmd.valid) {
            dock.hold(nowMs)
            return
        }
        val follow = settings.state.value.dockFollow
        val busy = dockBusy || dragUid != null || twistUid != null
        val event = dock.update(nowMs, hmd.x, hmd.y, hmd.z, hmd.headingDeg, motion.stillMs(nowMs), busy, reduceMotion, follow)
        if (event != null) report(event)
    }

    private fun updateStepCard(nowMs: Long) {
        if (!settingUp) {
            if (stepCard.placed) stepCard.reset()
            return
        }
        if (!hmd.valid) {
            if (!stepCard.placed && nowMs - shownAtFrameMs >= HEAD_POSE_WAIT_MS) stepCard.place(0.0, NO_POSE_EYE_M, 0.0, NO_POSE_HEADING)
            return
        }
        val first = !stepCard.placed
        if (stepCard.update(nowMs, hmd.x, hmd.y, hmd.z, hmd.headingDeg)) {
            GaiaLog.evt("step_card_moved", "reason" to if (first) "start" else "away")
        }
    }

    private fun report(event: DockEvent) {
        if (event == DockEvent.AUTO_UNPINNED) {
            _state.update { it.copy(dockPinned = false) }
            showNotice(NoticeKey.DOCK_UNPINNED)
        } else {
            GaiaLog.evt("dock_moved", "reason" to event.reason)
        }
    }

    private fun expireNotice(nowMs: Long) {
        if (_state.value.notice == null) return
        if (noticeShownAtMs == NOT_SET) noticeShownAtMs = nowMs
        if (nowMs - noticeShownAtMs >= SafetyConfig.NOTICE_MS) {
            noticeShownAtMs = NOT_SET
            _state.update { it.copy(notice = null) }
        }
    }

    private fun expireRevealedMarker(nowMs: Long) {
        if (_state.value.revealedMarker == null) return
        if (revealedAtMs == NOT_SET) revealedAtMs = nowMs
        if (nowMs - revealedAtMs >= SafetyConfig.NOTICE_MS) {
            revealedAtMs = NOT_SET
            _state.update { it.copy(revealedMarker = null) }
        }
    }

    private fun updateFades(nowMs: Long) {
        if (lastFadeMs != NOT_SET && nowMs - lastFadeMs < MS_PER_S / GardenConfig.FADE_EVAL_HZ) return
        lastFadeMs = nowMs
        val garden = _state.value
        val catalog = (catalogs.state.value as? CatalogState.Ready)?.catalog ?: return
        val transform = garden.align.transform ?: return
        val plan = plans.state.value.plan
        val fadeWalking = settings.state.value.fadeWalking
        val ruled = rules.state.value.result
        val manual = garden.fadeManual || garden.align.fromAligned
        val items =
            plan.items.mapNotNull { item ->
                val type = catalog[item.typeId] ?: return@mapNotNull null
                val base = ruled.baseM(item) + (ground.state.value.autoDy[item.uid] ?: 0.0)
                FadeItem(item.uid, item.footprint(type), base, base + type.heightM)
            }
        updateDockBlockers(items, transform)
        if (!PlatformConfig.FADES_ON) return
        val user = userPose()
        val result =
            if (user != null) {
                fades.evaluate(items, user.position, hmd.y - transform.groundY, motion.speedMps, fadeWalking, manual, nowMs)
            } else {
                fades.evaluate(items, FAR_AWAY, 0.0, 0.0, false, manual, nowMs)
            }
        if (result.changed) GaiaLog.emit(Evt("items_faded", "count" to result.faded.size, "reason" to result.reason.evt))
        if (result.faded != garden.faded) _state.update { it.copy(faded = result.faded) }
    }

    private fun updateDockBlockers(items: List<FadeItem>, transform: AlignTransform) {
        val user = userPose()
        val blockers =
            if (user == null || !dockPlaced) {
                emptySet()
            } else {
                val eye = Vec3(user.position.x, hmd.y - transform.groundY, user.position.z)
                val center = AlignMath.toPlan(transform, Vec2(dock.x, dock.z))
                val yaw = Math.toRadians(dock.yawDeg)
                val axis = AlignMath.toPlan(transform, Vec2(dock.x + cos(yaw), dock.z + sin(yaw))) - center
                val dockAt = Vec3(center.x, dock.y - transform.groundY, center.z)
                DockOcclusion.blockers(items, eye, dockAt, axis, DockConfig.W_M / 2, DockConfig.H_M / 2)
            }
        val previous = _state.value.dockBlockers
        if (blockers == previous) return
        if (blockers.size != previous.size) GaiaLog.evt("dock_blockers", "count" to blockers.size)
        _state.update { it.copy(dockBlockers = blockers) }
    }

    private fun updateLod(nowMs: Long) {
        if (lastLodMs != NOT_SET && nowMs - lastLodMs < MS_PER_S / GardenConfig.LOD_EVAL_HZ) return
        lastLodMs = nowMs
        val user = userPose() ?: return
        val result = lods.evaluate(plans.state.value.plan.items, user.position)
        if (result.countsChanged) GaiaLog.evt("lod_state", "near" to result.near, "ph" to result.ph, "hidden" to result.hidden)
        if (result.changed) _state.update { it.copy(lod = result.states) }
    }

    private fun updateMapUser(nowMs: Long) {
        if (lastMapMs != NOT_SET && nowMs - lastMapMs < MS_PER_S / DockConfig.MINIMAP_HZ) return
        lastMapMs = nowMs
        _mapUser.value = userPose()
    }

    private fun restoreWindow(moment: String) {
        val ok = host?.restoreWindow() ?: false
        restored = ok
        GaiaLog.evt("window_restored", "ok" to ok, "when" to moment)
    }

    private companion object {
        const val NOT_SET = Long.MIN_VALUE
        const val TOUR_EVENT_BUFFER = 8
        const val HEAD_POSE_WAIT_MS = 2000L
        const val CLOSE_WAIT_MS = 3000L
        const val NO_POSE_EYE_M = 1.60
        const val NO_POSE_HEADING = 270.0
        const val MS_PER_S = 1000L
        const val REBASE_RECENTER = "recenter"
        const val REBASE_RESUME = "resume"
        val FAR_AWAY = Vec2(1e9, 1e9)
    }
}
