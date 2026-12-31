package com.uaybalam.gaia.domain

import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.config.PreviewClip
import com.uaybalam.gaia.config.PreviewMode
import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.catalog.CatalogState
import com.uaybalam.gaia.core.config.MapConfig
import com.uaybalam.gaia.core.config.PreviewConfig
import com.uaybalam.gaia.core.editor.EditorIntent
import com.uaybalam.gaia.core.editor.EditorMode
import com.uaybalam.gaia.core.editor.FreeSpot
import com.uaybalam.gaia.core.editor.NudgeDir
import com.uaybalam.gaia.core.editor.Snap
import com.uaybalam.gaia.core.garden.AlignMath
import com.uaybalam.gaia.core.geom.Angles
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import com.uaybalam.gaia.core.map.MapLayout
import com.uaybalam.gaia.core.map.MapTarget
import com.uaybalam.gaia.core.map.MapTransform
import com.uaybalam.gaia.core.plan.MapView
import com.uaybalam.gaia.core.plan.North
import com.uaybalam.gaia.core.plan.PlaceSource
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.PlanAction
import com.uaybalam.gaia.core.plan.Rejection
import com.uaybalam.gaia.core.plan.SiteFrame
import com.uaybalam.gaia.core.preview.DioramaSeat
import com.uaybalam.gaia.core.preview.DioramaTransform
import com.uaybalam.gaia.core.preview.PreviewCamera
import com.uaybalam.gaia.core.preview.PreviewFit
import com.uaybalam.gaia.core.preview.PreviewHit
import com.uaybalam.gaia.data.catalog.CatalogSource
import com.uaybalam.gaia.log.GaiaLog
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

enum class ViewTarget(val evt: String) { ITEM("item"), GROUND("ground"), NONE("none") }

class IndoorView(
    private val plans: PlanSession,
    private val coordinator: SessionCoordinator,
    private val catalogs: CatalogSource,
    private val display: IndoorDisplay,
    private val areaWidthDp: Double,
    private val areaHeightDp: Double,
    private val showItemPane: () -> Unit,
    scope: CoroutineScope,
) {
    private val live = MutableStateFlow<MapView?>(null)
    private val _dragging = MutableStateFlow(false)
    private val _refused = MutableStateFlow<Rejection?>(null)
    private var draggingItem = false

    val view: StateFlow<MapView> =
        combine(plans.state, live) { state, drag -> drag ?: state.plan.map }
            .stateIn(scope, SharingStarted.Eagerly, plans.state.value.plan.map)

    val dragging: StateFlow<Boolean> = _dragging.asStateFlow()

    val refused: StateFlow<Rejection?> = _refused.asStateFlow()

    val shown: MapView
        get() = live.value ?: plans.state.value.plan.map

    private val catalog: Catalog?
        get() = (catalogs.state.value as? CatalogState.Ready)?.catalog

    private val plan: Plan
        get() = plans.state.value.plan

    private val mode: PreviewMode
        get() = display.mode.value

    private val portal: Boolean
        get() = display.clip.value == PreviewClip.PORTAL

    fun lawnRadiusFactor(): Double = if (portal) PreviewConfig.PORTAL_LAWN_RADIUS_FACTOR else PreviewConfig.LAWN_RADIUS_FACTOR

    init {
        scope.launch {
            combine(plans.state.map { it.plan.id to it.ready }.distinctUntilChanged(), display.mode) { opened, _ -> opened }
                .collect { (id, ready) ->
                    yield()
                    if (ready && id.isNotEmpty()) report()
                }
        }
    }

    fun zoom(delta: Int) {
        val current = materialized()
        val max = if (mode == PreviewMode.SPATIAL_VIEW) PreviewConfig.MAX_ZOOM else MapConfig.MAX_ZOOM
        settle(current.copy(zoomLevel = (current.zoomLevel + delta).coerceIn(0, max)))
    }

    fun zoomTo(level: Int) = zoom(level - shown.zoomLevel)

    fun turn(direction: Int) {
        if (mode != PreviewMode.SPATIAL_VIEW) {
            GaiaLog.evt("intent_ignored", "reason" to "map_view")
            return
        }
        val current = materialized()
        settle(current.copy(azimuthDeg = PreviewCamera.turned(current.azimuthDeg, direction)))
    }

    fun reset() {
        val current = shown
        val fitted =
            if (mode == PreviewMode.SPATIAL_VIEW) {
                PreviewHit.resetView(plan, catalog, current.northUp)
            } else {
                val center = mapTransform(MapView(northUp = current.northUp)).center
                current.copy(zoomLevel = 0, centerX = center.x, centerZ = center.z)
            }
        settle(fitted)
    }

    fun north() {
        val bearing = plan.plot.northBearingDeg ?: return
        val current = materialized()
        if (mode == PreviewMode.SPATIAL_VIEW) {
            val north = SiteFrame.toSite(North.direction(bearing), SiteFrame.psi0(plan.plot))
            settle(current.copy(azimuthDeg = PreviewCamera.northUpAzimuth(north)))
        } else {
            settle(current.copy(northUp = !current.northUp))
        }
    }

    fun focus(uid: String) {
        if (mode != PreviewMode.SPATIAL_VIEW || display.inVolume.value) return
        val item = plan.item(uid) ?: return
        val current = materialized()
        settle(current.copy(centerX = item.x, centerZ = item.z, zoomLevel = max(current.zoomLevel, PreviewConfig.FOCUS_ZOOM)))
    }

    fun select(uid: String) {
        coordinator.edit(EditorIntent.Select(uid), canEdit = true, user = null)
        if (plans.state.value.editor.selectedUid == uid) focus(uid)
    }

    fun arm(typeId: String) {
        coordinator.edit(EditorIntent.Arm(typeId), canEdit = true, user = null)
    }

    fun setKeepPlacing(on: Boolean) {
        coordinator.edit(EditorIntent.SetKeepPlacing(on), canEdit = true, user = null)
    }

    fun cancel() {
        coordinator.edit(EditorIntent.Cancel, canEdit = true, user = null)
    }

    fun placeCenter(typeId: String) {
        val catalog = catalog ?: return
        val type = catalog[typeId] ?: return
        val state = plans.state.value
        val psi0 = SiteFrame.psi0(state.plan.plot)
        val c0 = Snap.point(target(), state.snap, psi0)
        val spot = FreeSpot.find(state.plan, catalog, type, Angles.normalize(psi0), c0, state.snap.stepM) ?: c0
        edit(EditorIntent.PlaceAt(typeId, spot, PlaceSource.CENTER))
    }

    fun edit(intent: EditorIntent) {
        val outcome = coordinator.edit(intent, canEdit = true, user = null)
        if (outcome.rejection == Rejection.MAX_ITEMS) _refused.value = Rejection.MAX_ITEMS
    }

    fun onRefusedShown() {
        _refused.value = null
    }

    fun dragStart(onItem: String?) {
        val selected = plans.state.value.editor.selectedUid
        draggingItem = onItem != null && onItem == selected
        if (draggingItem) {
            coordinator.edit(EditorIntent.DragStart(onItem!!), canEdit = true, user = null)
        } else {
            live.value = materialized()
            _dragging.value = true
        }
    }

    fun dragBy(dxDp: Double, dyDp: Double) {
        if (draggingItem) {
            val d = planDelta(dxDp, dyDp)
            coordinator.edit(EditorIntent.DragBy(d.x, d.z), canEdit = true, user = null)
            return
        }
        val current = live.value ?: return
        live.value =
            if (mode == PreviewMode.SPATIAL_VIEW) {
                val (azimuth, elevation) = PreviewCamera.dragged(current.azimuthDeg, current.elevationDeg, dxDp, dyDp)
                current.copy(azimuthDeg = azimuth, elevationDeg = elevation)
            } else {
                val t = mapTransform(current)
                val moved = t.center + AlignMath.rotate(-t.phiDeg, Vec2(-dxDp / t.scale, -dyDp / t.scale))
                val clamped = mapTransform(current.copy(centerX = moved.x, centerZ = moved.z)).center
                current.copy(centerX = clamped.x, centerZ = clamped.z)
            }
    }

    fun dragEnd(cancelled: Boolean = false) {
        if (draggingItem) {
            draggingItem = false
            coordinator.edit(if (cancelled) EditorIntent.Cancel else EditorIntent.DragEnd, canEdit = true, user = null)
            return
        }
        val ended = live.value
        live.value = null
        _dragging.value = false
        if (ended != null && !cancelled) settle(ended)
    }

    fun tap(p: Vec2, target: ViewTarget, uid: String?, source: String? = null) {
        val fields = listOfNotNull("x" to p.x, "z" to p.z, "target" to target.evt, "uid" to uid, source?.let { "source" to it })
        GaiaLog.evt("view_tap", *fields.toTypedArray())
        if (target == ViewTarget.ITEM && uid != null && plans.state.value.editor.mode == EditorMode.Idle) {
            showItemPane()
            edit(EditorIntent.ItemTap(uid, p))
            if (plans.state.value.editor.selectedUid == uid) focus(uid)
        } else {
            edit(EditorIntent.MapTap(p))
        }
    }

    fun mapTap(canvas: Vec2) {
        val (point, uid) = mapHit(canvas)
        tap(point, if (uid != null) ViewTarget.ITEM else ViewTarget.GROUND, uid)
    }

    fun mapDragStart(canvas: Vec2) = dragStart(mapHit(canvas).second)

    private fun mapHit(canvas: Vec2): Pair<Vec2, String?> {
        val (point, target) = MapLayout.hit(mapTransform(shown), plan, catalog, canvas)
        return point to (target as? MapTarget.Item)?.uid
    }

    fun tapNone(source: String? = null) {
        val fields = listOfNotNull("target" to ViewTarget.NONE.evt, source?.let { "source" to it })
        GaiaLog.evt("view_tap", *fields.toTypedArray())
    }

    fun tapAt(p: Vec2) {
        if (mode == PreviewMode.MAP_2D) {
            mapTap(mapTransform(shown).toCanvas(p))
        } else {
            val t = diorama(shown)
            val point = t.viewToPlan(t.planToView(p, PreviewConfig.SOIL_TOP_M))
            val uid = plan.items.lastOrNull { item -> catalog?.get(item.typeId)?.let(item::footprint)?.contains(point) == true }?.uid
            tap(point, if (uid != null) ViewTarget.ITEM else ViewTarget.GROUND, uid)
        }
    }

    fun nudge(dir: NudgeDir) = edit(EditorIntent.NudgeBy(dir, forwardHeadingDeg()))

    var volumeForwardDeg: (() -> Double)? = null

    fun forwardHeadingDeg(): Double {
        val volume = volumeForwardDeg
        if (display.inVolume.value && volume != null) return volume()
        return if (mode == PreviewMode.SPATIAL_VIEW) {
            PreviewCamera.forwardHeadingDeg(shown.azimuthDeg, SiteFrame.psi0(plan.plot))
        } else {
            MapLayout.upHeadingDeg(mapTransform(shown).phiDeg)
        }
    }

    fun setAzimuth(azimuthDeg: Double, viewerYawDeg: Double) {
        val next = materialized().copy(azimuthDeg = Angles.normalize(azimuthDeg))
        coordinator.apply(PlanAction.SetMap(next))
        GaiaLog.evt("view_changed", "mode" to "volume", "azimuth" to next.azimuthDeg, "viewer" to viewerYawDeg)
    }

    fun target(current: MapView = shown): Vec2 =
        if (mode == PreviewMode.SPATIAL_VIEW) {
            val psi0 = SiteFrame.psi0(plan.plot)
            PreviewHit.targetOf(plan, current, PreviewFit.box(plan, catalog, psi0), psi0)
        } else {
            mapTransform(current).center
        }

    fun mapTransform(view: MapView): MapTransform = MapLayout.plan(plan, catalog, areaWidthDp, areaHeightDp, view)

    fun diorama(view: MapView, zoom: Double = view.zoomLevel.toDouble(), surfaceZ: Double? = null): DioramaTransform {
        val depth = if (portal) NO_DEPTH_LIMIT else display.depthM.value
        val seat = if (portal) DioramaSeat.BEHIND else DioramaSeat.IN_FRONT
        return PreviewHit.transform(plan, catalog, view, areaWidthDp, areaHeightDp, PlatformConfig.WINDOW_DP_PER_M, depth, zoom, surfaceZ, seat)
    }

    fun maxLawnRadiusM(): Double {
        if (portal) return Double.POSITIVE_INFINITY
        val fitScale = diorama(shown.copy(zoomLevel = 0)).scale * PlatformConfig.WINDOW_DP_PER_M
        return (areaWidthDp / 2 - PreviewConfig.PAD_DP) / fitScale
    }

    private fun planDelta(dxDp: Double, dyDp: Double): Vec2 {
        val current = shown
        if (mode == PreviewMode.MAP_2D) {
            val t = mapTransform(current)
            return AlignMath.rotate(-t.phiDeg, Vec2(dxDp / t.scale, dyDp / t.scale))
        }
        val t = diorama(current)
        val dpPerPlanMeter = t.scale * PlatformConfig.WINDOW_DP_PER_M
        val r = t.basis.r
        val away = Vec3(-t.basis.c.x, 0.0, -t.basis.c.z).normalized()
        val stretch = 1.0 / sin(Math.toRadians(current.elevationDeg))
        val site = (r * dxDp + away * (-dyDp * stretch)) * (1.0 / dpPerPlanMeter)
        return AlignMath.rotate(SiteFrame.psi0(plan.plot), Vec2(site.x, site.z))
    }

    private fun materialized(): MapView {
        val current = shown
        if (!current.isUnset) return current
        val center = target(current)
        return current.copy(centerX = center.x, centerZ = center.z)
    }

    private fun settle(next: MapView) {
        coordinator.apply(PlanAction.SetMap(next))
        report(next)
    }

    private fun report(current: MapView = shown) {
        val center = target(current)
        if (mode == PreviewMode.SPATIAL_VIEW) {
            GaiaLog.evt(
                "view_changed",
                "mode" to "preview",
                "azimuth" to current.azimuthDeg,
                "elevation" to current.elevationDeg,
                "zoom" to current.zoomLevel,
                "tx" to center.x,
                "tz" to center.z,
            )
        } else {
            GaiaLog.evt(
                "view_changed",
                "mode" to "map",
                "azimuth" to mapTransform(current).phiDeg,
                "elevation" to MAP_ELEVATION_DEG,
                "zoom" to current.zoomLevel,
                "tx" to center.x,
                "tz" to center.z,
            )
        }
    }

    private companion object {
        const val MAP_ELEVATION_DEG = 90.0
        const val NO_DEPTH_LIMIT = 0.0
    }
}
