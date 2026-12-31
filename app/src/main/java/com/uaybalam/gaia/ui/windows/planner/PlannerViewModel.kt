package com.uaybalam.gaia.ui.windows.planner

import androidx.compose.ui.graphics.ImageBitmap
import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.config.PreviewClip
import com.uaybalam.gaia.config.PreviewMode
import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.catalog.CatalogItem
import com.uaybalam.gaia.core.catalog.CatalogState
import com.uaybalam.gaia.core.config.EditorConfig
import com.uaybalam.gaia.core.editor.DeselectReason
import com.uaybalam.gaia.core.editor.EditorIntent
import com.uaybalam.gaia.core.editor.EditorMode
import com.uaybalam.gaia.core.editor.EditorState
import com.uaybalam.gaia.core.editor.NudgeDir
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.map.MapTransform
import com.uaybalam.gaia.core.preview.DioramaTransform
import com.uaybalam.gaia.core.plan.MapView
import com.uaybalam.gaia.core.plan.NorthSource
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.PlanAction
import com.uaybalam.gaia.core.plan.PlanIndex
import com.uaybalam.gaia.core.plan.PlanTotals
import com.uaybalam.gaia.core.importing.ImportError
import com.uaybalam.gaia.core.plan.Rejection
import com.uaybalam.gaia.core.plan.Snapshot
import com.uaybalam.gaia.core.settings.AppLanguage
import com.uaybalam.gaia.core.settings.AppSettings
import com.uaybalam.gaia.core.tour.TourId
import com.uaybalam.gaia.data.catalog.CatalogSource
import com.uaybalam.gaia.data.plans.PlanThumbnails
import com.uaybalam.gaia.data.thumbs.ThumbnailRepository
import com.uaybalam.gaia.domain.AutoSaver
import com.uaybalam.gaia.domain.GardenSession
import com.uaybalam.gaia.domain.GardenState
import com.uaybalam.gaia.domain.IndoorDisplay
import com.uaybalam.gaia.domain.IndoorView
import com.uaybalam.gaia.domain.InspectorPane
import com.uaybalam.gaia.domain.InspectorPanes
import com.uaybalam.gaia.domain.ViewTarget
import com.uaybalam.gaia.ui.windows.planner.preview.PreviewActions
import com.uaybalam.gaia.domain.LanguageSession
import com.uaybalam.gaia.domain.LinkCoordinator
import com.uaybalam.gaia.domain.OpenSource
import com.uaybalam.gaia.domain.PlanLibrary
import com.uaybalam.gaia.domain.PlanRules
import com.uaybalam.gaia.domain.PlanSession
import com.uaybalam.gaia.domain.RulesState
import com.uaybalam.gaia.domain.SessionCoordinator
import com.uaybalam.gaia.domain.SessionState
import com.uaybalam.gaia.domain.SunSession
import com.uaybalam.gaia.domain.TourSession
import com.uaybalam.gaia.domain.SettingsSession
import com.uaybalam.gaia.domain.SnapshotLibrary
import com.uaybalam.gaia.domain.ExportOutcome
import com.uaybalam.gaia.domain.PlanExport
import com.uaybalam.gaia.domain.PlanImports
import com.uaybalam.gaia.domain.BoundaryImport
import com.uaybalam.gaia.domain.BoundaryPreview
import com.uaybalam.gaia.ui.windows.planner.inspector.AddActions
import com.uaybalam.gaia.ui.windows.planner.inspector.ItemActions
import com.uaybalam.gaia.ui.windows.planner.inspector.PlansActions
import com.uaybalam.gaia.ui.windows.planner.inspector.PlotActions
import com.uaybalam.gaia.ui.windows.planner.inspector.SettingsActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val pane: InspectorPane,
    val settings: AppSettings,
    val index: PlanIndex,
    val saveFailed: Boolean,
)

data class PlannerUiState(
    val openFailed: Boolean,
    val exitReminderPending: Boolean,
    val plan: Plan,
    val editor: EditorState,
    val totals: PlanTotals,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val catalog: Catalog?,
    val catalogLoading: Boolean,
    val failedUrl: String?,
    val rules: RulesState,
)

class PlannerViewModel(
    private val session: GardenSession,
    plans: PlanSession,
    private val coordinator: SessionCoordinator,
    private val saver: AutoSaver,
    private val library: PlanLibrary,
    private val settings: SettingsSession,
    languages: LanguageSession,
    private val links: LinkCoordinator,
    catalogs: CatalogSource,
    rules: PlanRules,
    thumbnails: ThumbnailRepository,
    private val sun: SunSession,
    private val snapshots: SnapshotLibrary,
    private val export: PlanExport,
    private val planImports: PlanImports,
    private val boundaryImport: BoundaryImport,
    private val planThumbs: PlanThumbnails,
    private val indoor: IndoorView,
    display: IndoorDisplay,
    onMapDrawn: (Long, Int) -> Unit,
    private val panes: InspectorPanes,
    private val warningsRequest: MutableStateFlow<Boolean>,
    private val tours: TourSession,
    private val scope: CoroutineScope,
) {
    private val _plotError = MutableStateFlow<Rejection?>(null)

    val thumbs: StateFlow<Map<String, ImageBitmap>> = thumbnails.state

    val language: StateFlow<AppLanguage?> = languages.choice

    val previewMode: StateFlow<PreviewMode> = display.mode

    val previewDepthM: StateFlow<Double> = display.depthM

    val previewClip: StateFlow<PreviewClip> = display.clip

    val inVolume: StateFlow<Boolean> = display.inVolume

    val view: StateFlow<MapView> = indoor.view

    val viewDragging: StateFlow<Boolean> = indoor.dragging

    val refused: StateFlow<Rejection?> = indoor.refused

    fun mapTransform(view: MapView): MapTransform = indoor.mapTransform(view)

    val mapActions =
        MapActions(
            onTap = indoor::mapTap,
            onDragStart = indoor::mapDragStart,
            onDrag = indoor::dragBy,
            onDragEnd = indoor::dragEnd,
            onZoomIn = { indoor.zoom(1) },
            onZoomOut = { indoor.zoom(-1) },
            onFit = indoor::reset,
            onNorthUp = indoor::north,
            onDrawn = onMapDrawn,
        )

    val previewActions =
        PreviewActions(
            onZoomIn = { indoor.zoom(1) },
            onZoomOut = { indoor.zoom(-1) },
            onTurnLeft = { indoor.turn(-1) },
            onTurnRight = { indoor.turn(1) },
            onReset = indoor::reset,
            onNorth = indoor::north,
        )

    fun diorama(view: MapView, zoom: Double, surfaceZ: Double?): DioramaTransform = indoor.diorama(view, zoom, surfaceZ)

    fun maxLawnRadiusM(): Double = indoor.maxLawnRadiusM()

    fun lawnRadiusFactor(): Double = indoor.lawnRadiusFactor()

    fun viewTarget(view: MapView): Vec2 = indoor.target(view)

    fun onPreviewTap(hit: Vec2?, uid: String?, onEntity: Boolean) {
        when {
            uid != null -> indoor.tap(hit ?: state.value.plan.item(uid)?.position ?: Vec2.ZERO, ViewTarget.ITEM, uid)
            hit != null && onEntity -> indoor.tap(hit, ViewTarget.GROUND, null)
            else -> indoor.tapNone()
        }
    }

    fun onViewDragStart(uid: String?) = indoor.dragStart(uid)

    fun onViewDrag(dxDp: Double, dyDp: Double) = indoor.dragBy(dxDp, dyDp)

    fun onViewDragEnd(cancelled: Boolean) = indoor.dragEnd(cancelled)

    fun zoneOffsetSeconds(): Int = sun.zoneOffsetSeconds()

    val warningsAsked: StateFlow<Boolean> = warningsRequest.asStateFlow()

    val plotError: StateFlow<Rejection?> = _plotError.asStateFlow()

    val libraryState: StateFlow<LibraryUiState> =
        combine(panes.pane, settings.state, library.index, saver.saveFailed, ::LibraryUiState)
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                LibraryUiState(panes.pane.value, settings.state.value, library.index.value, saver.saveFailed.value),
            )

    fun shownPane(itemShown: Boolean): InspectorPane = panes.shown(itemShown)

    val addActions =
        AddActions(
            onBack = panes::backToSummary,
            onArm = indoor::arm,
            onPlaceCenter = indoor::placeCenter,
            onKeepPlacing = indoor::setKeepPlacing,
            onCancel = indoor::cancel,
        )

    val itemActions =
        ItemActions(
            onBack = ::onItemBack,
            onClose = ::onCloseItem,
            onBuy = ::onBuy,
            onRotate = { indoor.edit(EditorIntent.Rotate(it)) },
            onDuplicate = { indoor.edit(EditorIntent.Duplicate) },
            onDelete = { indoor.edit(EditorIntent.Delete) },
            onNudge = indoor::nudge,
        )

    val plansActions =
        PlansActions(
            onBack = panes::backToSummary,
            onRename = library::rename,
            onNew = library::create,
            onDuplicate = library::duplicate,
            onDelete = library::delete,
            onOpen = library::open,
            onSaveSnapshot = { snapshots.save() },
            onRestoreSnapshot = snapshots::restore,
            onDeleteSnapshot = snapshots::delete,
            onExport = { export.export() },
            onIncludeLocation = export::setIncludeLocation,
            onImportPlan = planImports::start,
        )

    val boundaryPreview: StateFlow<BoundaryPreview?> = boundaryImport.preview

    val boundaryImportFailed: StateFlow<ImportError?> = boundaryImport.failed

    val planImportFailed: StateFlow<Boolean> = planImports.failed

    fun canImport(): Boolean = planImports.available()

    fun onApplyImport() = boundaryImport.apply()

    fun onCancelImport() = boundaryImport.cancel()

    fun onImportFailureShown() {
        boundaryImport.onFailureShown()
        planImports.onFailureShown()
    }

    val includeLocation: StateFlow<Boolean> = export.includeLocation

    val exporting: StateFlow<Boolean> = export.running

    val exportOutcome: StateFlow<ExportOutcome?> = export.outcome

    fun canExport(): Boolean = export.available()

    fun onExportOutcomeShown() = export.onOutcomeShown()

    val planThumbImages: StateFlow<Map<String, ImageBitmap>> = planThumbs.images

    fun loadPlanThumbs(index: PlanIndex) = planThumbs.load(index)

    val snapshotList: StateFlow<List<Snapshot>> = snapshots.list

    fun hasDefaultName(snapshot: Snapshot): Boolean = snapshots.hasDefaultName(snapshot)

    val plotActions =
        PlotActions(
            onBack = panes::backToSummary,
            onRect = { w, d -> applyPlot(PlanAction.SetRect(w, d)) },
            onClear = { applyPlot(PlanAction.ClearBoundary) },
            onEdgeLength = { edge, length -> applyPlot(PlanAction.SetEdgeLength(edge, length)) },
            onLocation = { applyPlot(PlanAction.SetLocation(it)) },
            onNorth = { applyPlot(PlanAction.SetNorth(it, NorthSource.TYPED)) },
            onImportBoundary = boundaryImport::start,
        )

    val settingsActions =
        SettingsActions(
            onBack = panes::backToSummary,
            onLanguage = languages::choose,
            onBreakMinutes = settings::setBreakMinutes,
            onDockFollow = settings::setDockFollow,
            onFadeWalking = settings::setFadeWalking,
            onGardenVolume = settings::setGardenVolume,
            onShowLabels = settings::setShowLabels,
            onSnapOn = settings::setSnapOn,
            onReduceMotion = settings::setReduceMotion,
            onUnits = settings::setUnits,
            onGridStep = settings::setGridStep,
            onLabelScale = settings::setLabelScale,
            onRegion = settings::setRegion,
            onTakeTour = ::onTakeTour,
            onControls = tours::showControls,
            onGardenTour = tours::setGardenTourDue,
        )

    private fun onTakeTour() {
        panes.backToSummary()
        tours.start(TourId.WINDOW)
    }

    val state: StateFlow<PlannerUiState> =
        combine(session.state, plans.state, catalogs.state, links.failedUrl, rules.state, ::uiState)
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                uiState(session.state.value, plans.state.value, catalogs.state.value, links.failedUrl.value, rules.state.value),
            )

    fun onGoToGarden(source: OpenSource) = session.goToGarden(source)

    fun onOpenPlans() = panes.show(InspectorPane.PLANS)

    fun onOpenPlot() = panes.show(InspectorPane.PLOT)

    fun onShowWarnings() {
        panes.show(InspectorPane.SUMMARY)
        warningsRequest.value = true
    }

    fun onWarningsShown() {
        warningsRequest.value = false
    }

    fun onPlotErrorShown() {
        _plotError.value = null
    }

    private fun applyPlot(action: PlanAction) {
        _plotError.value = coordinator.applyPlot(action).rejection
    }

    fun onToggleAdd() = panes.toggle(InspectorPane.ADD)

    fun onToggleShopping() = panes.toggle(InspectorPane.SHOPPING)

    fun onTogglePlans() = panes.toggle(InspectorPane.PLANS)

    fun onToggleSettings() = panes.toggle(InspectorPane.SETTINGS)

    fun onBackToSummary() = panes.backToSummary()

    fun onOpenTypeLink(type: CatalogItem) = links.open(type, 0)

    fun onSaveFailureShown() = saver.onSaveFailureShown()

    fun onExitReminderShown() = session.onExitReminderShown()

    fun onOpenFailureShown() = session.onOpenFailureShown()

    fun onTryAgain() = session.retryOpen()

    fun onPlannerForeground() = session.onPlannerForeground()

    fun onPlannerBackground() {
        scope.launch { saver.flush() }
    }

    fun onUndo() = coordinator.undo()

    fun onRedo() = coordinator.redo()

    fun onSelect(uid: String) {
        panes.showItem()
        indoor.select(uid)
    }

    fun onCloseItem() {
        coordinator.edit(EditorIntent.Deselect(DeselectReason.CANCEL), canEdit = true, user = null)
    }

    private fun onItemBack() {
        panes.backToSummary()
        onCloseItem()
    }

    fun onRefusedShown() = indoor.onRefusedShown()

    fun onKey(keyCode: Int, ctrl: Boolean, shift: Boolean): Boolean {
        if (!PlatformConfig.KEY_EVENTS) return false
        val shortcut = WindowKeys.shortcut(keyCode, ctrl, shift) ?: return false
        val editor = state.value.editor
        when (shortcut) {
            WindowShortcut.UNDO -> onUndo()
            WindowShortcut.REDO -> onRedo()
            WindowShortcut.CANCEL -> {
                if (editor.mode == EditorMode.Idle && !editor.hasSelection) return false
                indoor.cancel()
            }
            else -> {
                if (editor.selectedUid == null) return false
                when (shortcut) {
                    WindowShortcut.NUDGE_FORWARD -> indoor.nudge(NudgeDir.FORWARD)
                    WindowShortcut.NUDGE_BACK -> indoor.nudge(NudgeDir.BACK)
                    WindowShortcut.NUDGE_LEFT -> indoor.nudge(NudgeDir.LEFT)
                    WindowShortcut.NUDGE_RIGHT -> indoor.nudge(NudgeDir.RIGHT)
                    WindowShortcut.ROTATE_CW -> indoor.edit(EditorIntent.Rotate(EditorConfig.ROTATE_SMALL_DEG))
                    WindowShortcut.ROTATE_CCW -> indoor.edit(EditorIntent.Rotate(-EditorConfig.ROTATE_SMALL_DEG))
                    WindowShortcut.DUPLICATE -> indoor.edit(EditorIntent.Duplicate)
                    WindowShortcut.DELETE -> indoor.edit(EditorIntent.Delete)
                    else -> return false
                }
            }
        }
        return true
    }

    fun onClearItems() = coordinator.clearItems()

    fun onBuy(index: Int) = session.buyFromWindow(index)

    fun onLinkCopied() = links.onLinkCopied()

    fun onFailureClosed() = links.dismissFailure()

    private fun uiState(garden: GardenState, plan: SessionState, catalog: CatalogState, failedUrl: String?, rules: RulesState) =
        PlannerUiState(
            openFailed = garden.openFailed,
            exitReminderPending = garden.exitReminderPending,
            plan = plan.plan,
            editor = plan.editor,
            totals = plan.totals,
            canUndo = plan.undo.canUndo,
            canRedo = plan.undo.canRedo,
            catalog = (catalog as? CatalogState.Ready)?.catalog,
            catalogLoading = catalog is CatalogState.Loading || !plan.ready,
            failedUrl = failedUrl,
            rules = rules,
        )
}
