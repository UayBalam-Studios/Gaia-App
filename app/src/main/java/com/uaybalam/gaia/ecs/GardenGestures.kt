package com.uaybalam.gaia.ecs

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.gesture.SpatialDragValue
import com.pico.spatial.ui.foundation.gesture.SpatialPointerInfo
import com.pico.spatial.ui.foundation.gesture.SpatialRotateValue
import com.pico.spatial.ui.foundation.gesture.SpatialTapValue
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.geometry.Offset3D
import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.garden.MarkerId
import com.uaybalam.gaia.core.garden.PressInput
import com.uaybalam.gaia.core.garden.PressRelease
import com.uaybalam.gaia.core.garden.PressTracker
import com.uaybalam.gaia.core.garden.RayTap
import com.uaybalam.gaia.core.garden.TapDedupe
import com.uaybalam.gaia.core.garden.TwistMath
import com.uaybalam.gaia.core.geom.Quat
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import com.uaybalam.gaia.log.GaiaLog

sealed interface TapTarget {
    data object Ground : TapTarget

    data class Item(val uid: String) : TapTarget

    data class Marker(val id: MarkerId) : TapTarget

    data class Corner(val index: Int) : TapTarget

    data class Post(val edge: Int) : TapTarget

    data class Pin(val uid: String) : TapTarget

    data object DockBar : TapTarget

    val evt: String
        get() =
            when (this) {
                Ground -> "ground"
                is Item -> "item"
                is Marker -> "marker"
                is Corner -> "corner"
                is Post -> "post"
                is Pin -> "pin"
                DockBar -> "dock_bar"
            }
}

class TapSample(
    val pxX: Float,
    val pxY: Float,
    val pxZ: Float,
    val stage: Vec3?,
    val entity: Entity?,
    val target: TapTarget,
    val kind: String = KIND_DEBUG,
    val input: PressInput = PressInput.RAY,
) {
    companion object {
        const val KIND_DEBUG = "debug"
    }
}

class DragSample(
    val pxX: Float,
    val pxY: Float,
    val pxZ: Float,
    val dxM: Double,
    val dyM: Double,
    val dzM: Double,
    val entity: Entity?,
    val itemUid: String?,
    val ground: Vec2? = null,
    val input: PressInput = PressInput.RAY,
    val tMs: Long = 0L,
    val dockBar: Boolean = false,
    val rayFrom: Vec3? = null,
    val rayDir: Vec3? = null,
)

interface GestureSink {
    fun onTap(sample: TapSample)

    fun onPressDown() {}

    fun onItemPress(uid: String, input: PressInput) {}

    fun onDragStart()

    fun onDrag(sample: DragSample)

    fun onDragEnd(cancelled: Boolean, tMs: Long)

    fun onTwistStart(uid: String, input: PressInput) {}

    fun onTwist(deltaDeg: Double) {}

    fun onTwistEnd(cancelled: Boolean) {}

    fun onItemLongPress(uid: String, input: PressInput): Boolean = false

    fun onGroundLongPress(input: PressInput): Boolean = false
}

class GardenGestures(private val sink: () -> GestureSink) : FrameDriver.Ticker {
    var content: SpatialViewContent? = null
    var pxToMeters: (Float) -> Double = { 0.0 }
    var resolve: (Entity) -> TapTarget = { TapTarget.Ground }

    var isGround: (Entity) -> Boolean = { false }

    var groundY: () -> Double = { 0.0 }

    var space: Entity? = null

    private val presses = PressTracker<TapTarget>()
    private val dedupe = TapDedupe()
    private val main = Handler(Looper.getMainLooper())

    private var twistUid: String? = null

    fun isItem(entity: Entity): Boolean = resolve(entity) is TapTarget.Item

    override fun tick(nowMs: Long) {
        if (presses.pressed == 0 || twistUid != null) return
        val now = SystemClock.uptimeMillis()
        presses.takeLongPress(now, GardenConfig.LONG_PRESS_MS) { it is TapTarget.Item }?.let { long ->
            val uid = (long.target as? TapTarget.Item)?.uid
            if (uid != null && sink().onItemLongPress(uid, long.input)) presses.consume(long.pointer)
        }
        presses.takeLongPress(now, GardenConfig.GROUND_MENU_MS) { it == TapTarget.Ground }?.let { long ->
            if (sink().onGroundLongPress(long.input)) presses.consume(long.pointer)
        }
    }

    fun onRotateStart(value: SpatialRotateValue) {
        val uid = (value.targetEntity?.let(resolve) as? TapTarget.Item)?.uid ?: return
        twistUid = uid
        presses.consumeAll()
        sink().onTwistStart(uid, PlatformConfig.inputOf(value.leftInteractionKind))
        onRotate(value)
    }

    fun onRotate(value: SpatialRotateValue) {
        if (twistUid == null) return
        val rotation = value.rotation
        val axis = rotation.axis
        val delta =
            TwistMath.yawDelta(rotation.degree.toDouble(), axis.x.toDouble(), axis.y.toDouble(), axis.z.toDouble(), PlatformConfig.TWIST_YAW_SIGN)
        if (delta != 0.0) sink().onTwist(delta)
    }

    fun onRotateEnd(cancelled: Boolean) {
        if (twistUid == null) return
        twistUid = null
        sink().onTwistEnd(cancelled)
    }

    fun reset() {
        presses.clear()
        dedupe.reset()
        twistUid = null
        main.removeCallbacksAndMessages(null)
    }

    fun onTap(value: SpatialTapValue) {
        val kind = value.interactionKind
        val p = value.position
        val entity = value.targetEntity
        val target = entity?.let(resolve) ?: TapTarget.Ground
        val stage = toStage(p)
        if (target == TapTarget.Ground) {
            val at = stage?.let { RayTap.groundPoint(it, groundY()) } ?: return
            deliver(TapSample(p.x, p.y, p.z, Vec3(at.x, groundY(), at.z), entity, target, kind.name, PlatformConfig.inputOf(kind)), VIA_TAP)
            return
        }
        deliver(TapSample(p.x, p.y, p.z, stage, entity, target, kind.name, PlatformConfig.inputOf(kind)), VIA_TAP)
    }

    fun onPointer(events: List<SpatialPointerInfo>): Boolean {
        for (info in events) {
            when {
                info.isDownEvent() -> down(info)
                info.isUpEvent() -> up(info)
            }
        }
        return false
    }

    private fun down(info: SpatialPointerInfo) {
        val pointer = info.pointerId.value
        sink().onPressDown()
        val input = PlatformConfig.inputOf(info.kind)
        val entity = info.targetedEntity
        val onGround = entity == null || isGround(entity)
        val target = if (entity == null || onGround) TapTarget.Ground else resolve(entity)
        val hit = toStage(info.position3D)
        val ours = (onGround || target != TapTarget.Ground) && hit != null && (!onGround || RayTap.groundPoint(hit, groundY()) != null)
        if (target is TapTarget.Item) sink().onItemPress(target.uid, input)
        if (!ours || hit == null) {
            presses.forget(pointer)
            return
        }
        presses.down(pointer, target, hit, input, info.kind.name, info.uptimeMillis, rotationOf(info), deviceOf(info))
    }

    private fun up(info: SpatialPointerInfo) {
        val release = presses.up(info.pointerId.value, info.uptimeMillis, rotationOf(info), deviceOf(info)) ?: return
        judge(release)
    }

    private fun judge(release: PressRelease<TapTarget>) {
        val tap = release.tap
        GaiaLog.evt(
            "press",
            "input" to release.input.evt,
            "kind" to release.kind,
            "on" to release.target.evt,
            "tap" to tap,
            "ms" to release.durationMs,
            "turn" to release.turnDeg,
            "travel" to release.travelM,
            "consumed" to release.consumed,
        )
        if (release.consumed) {
            dedupe.accept(release.target, null, SystemClock.uptimeMillis())
            return
        }
        if (!tap) return
        val target = release.target
        val stage =
            if (target == TapTarget.Ground) {
                val y = groundY()
                RayTap.groundPoint(release.hit, y)?.let { Vec3(it.x, y, it.z) } ?: return
            } else {
                release.hit
            }
        deliver(TapSample(0f, 0f, 0f, stage, null, target, release.kind, release.input), VIA_PRESS)
    }

    private fun deliver(sample: TapSample, via: String) {
        val at = if (sample.target == TapTarget.Ground) sample.stage?.let { Vec2(it.x, it.z) } else null
        if (!dedupe.accept(sample.target, at, SystemClock.uptimeMillis())) {
            GaiaLog.evt("tap_merged", "via" to via, "on" to sample.target.evt)
            return
        }
        sink().onTap(sample)
    }

    private fun rotationOf(info: SpatialPointerInfo): Quat? = runCatching { info.inputDevicePose.rawRotation.toCore() }.getOrNull()

    private fun deviceOf(info: SpatialPointerInfo): Vec3? = runCatching { toStage(info.inputDevicePose.rawPosition) }.getOrNull()

    private fun Rotation3D.toCore(): Quat = toQuaternion().let { Quat(it.x.toDouble(), it.y.toDouble(), it.z.toDouble(), it.w.toDouble()) }

    private fun toStage(p: Offset3D): Vec3? =
        content?.let { c ->
            runCatching {
                c.convertPosition(Vector3(p.x, p.y, p.z), ViewCoordinateSpace.Local, c.localSpatialCoordinateSpace)
            }.getOrNull()
        }?.let { Vec3(it.x.toDouble(), it.y.toDouble(), it.z.toDouble()) }

    fun onSyntheticHit(x: Double, y: Double, z: Double) {
        sink().onTap(TapSample(0f, 0f, 0f, Vec3(x, y, z), null, TapTarget.Ground, TapSample.KIND_DEBUG))
    }

    fun onSyntheticPress(input: PressInput, x: Double, z: Double, ms: Long, move: Double) {
        val y = groundY()
        val t = SystemClock.uptimeMillis()
        val hand = input != PressInput.RAY
        val kind = "debug_${input.evt}"
        sink().onPressDown()
        presses.down(SYNTHETIC_POINTER, TapTarget.Ground, Vec3(x, y, z), input, kind, t, Quat.aboutY(0.0), Vec3(0.0, HAND_Y_M, 0.0))
        val rotation = if (hand) Quat.aboutY(0.0) else Quat.aboutY(Math.toRadians(move))
        val device = if (hand) Vec3(move, HAND_Y_M, 0.0) else Vec3(0.0, HAND_Y_M, 0.0)
        presses.up(SYNTHETIC_POINTER, t + ms, rotation, device)?.let(::judge)
    }

    fun onSyntheticItemTap(uid: String) {
        sink().onTap(TapSample(0f, 0f, 0f, null, null, TapTarget.Item(uid)))
    }

    fun onSyntheticTarget(target: TapTarget) {
        sink().onTap(TapSample(0f, 0f, 0f, null, null, target))
    }

    fun onSyntheticTwist(uid: String, deg: Double) {
        sink().onPressDown()
        twistUid = uid
        presses.consumeAll()
        sink().onTwistStart(uid, PressInput.GAZE)
        for (i in 1..SYNTHETIC_STEPS) sink().onTwist(deg / SYNTHETIC_STEPS)
        twistUid = null
        sink().onTwistEnd(false)
    }

    fun onSyntheticHold(uid: String, input: PressInput, heldMs: Long) {
        val t = SystemClock.uptimeMillis()
        sink().onPressDown()
        sink().onItemPress(uid, input)
        presses.down(SYNTHETIC_POINTER, TapTarget.Item(uid), Vec3(0.0, 0.0, 0.0), input, TapSample.KIND_DEBUG, t, null, null)
        main.postDelayed({ presses.up(SYNTHETIC_POINTER, t + heldMs, null, null)?.let(::judge) }, heldMs)
    }

    fun onSyntheticDrag(uid: String, dx: Double, dz: Double) {
        sink().onDragStart()
        val t = SystemClock.uptimeMillis()
        sink().onDrag(DragSample(0f, 0f, 0f, dx, 0.0, dz, null, uid, tMs = t))
        sink().onDragEnd(false, t)
    }

    fun onSyntheticHandDrag(uid: String, dx: Double, dz: Double, input: PressInput) {
        val t0 = SystemClock.uptimeMillis()
        sink().onPressDown()
        sink().onItemPress(uid, input)
        sink().onDragStart()
        for (i in 1..SYNTHETIC_STEPS + SYNTHETIC_HOLD_STEPS) {
            val moving = i <= SYNTHETIC_STEPS
            val sx = if (moving) dx / SYNTHETIC_STEPS else 0.0
            val sz = if (moving) dz / SYNTHETIC_STEPS else 0.0
            sink().onDrag(DragSample(0f, 0f, 0f, sx, 0.0, sz, null, uid, input = input, tMs = t0 + i * SYNTHETIC_STEP_MS))
        }
        sink().onDragEnd(false, t0 + (SYNTHETIC_STEPS + SYNTHETIC_HOLD_STEPS + 1) * SYNTHETIC_STEP_MS)
    }

    fun onSyntheticDockDrag(input: PressInput, dx: Double, dy: Double, dz: Double, rayFrom: Vec3, dockAt: Vec3) {
        val t0 = SystemClock.uptimeMillis()
        val ray = input == PressInput.RAY
        sink().onPressDown()
        sink().onDragStart()
        for (i in 0..SYNTHETIC_STEPS + SYNTHETIC_HOLD_STEPS) {
            val done = i.coerceAtMost(SYNTHETIC_STEPS).toDouble() / SYNTHETIC_STEPS
            val moving = i in 1..SYNTHETIC_STEPS
            val aim = Vec3(dockAt.x + dx * done, dockAt.y + dy * done, dockAt.z + dz * done)
            val sx = if (moving) dx / SYNTHETIC_STEPS else 0.0
            val sy = if (moving) dy / SYNTHETIC_STEPS else 0.0
            val sz = if (moving) dz / SYNTHETIC_STEPS else 0.0
            sink().onDrag(
                DragSample(
                    0f,
                    0f,
                    0f,
                    sx,
                    sy,
                    sz,
                    null,
                    null,
                    input = input,
                    tMs = t0 + i * SYNTHETIC_STEP_MS,
                    dockBar = true,
                    rayFrom = if (ray) rayFrom else null,
                    rayDir = if (ray) aim - rayFrom else null,
                ),
            )
        }
        sink().onDragEnd(false, t0 + (SYNTHETIC_STEPS + SYNTHETIC_HOLD_STEPS + 1) * SYNTHETIC_STEP_MS)
    }

    fun onDragStart() = sink().onDragStart()

    fun onDrag(value: SpatialDragValue) {
        val d = value.dragAmount
        val entity = value.targetEntity
        val target = entity?.let(resolve)
        val uid = (target as? TapTarget.Item)?.uid
        val input = PlatformConfig.inputOf(value.interactionKind)
        val ray = if (input == PressInput.RAY) rayOf(value) else null
        val ground = ray?.let { (from, dir) -> RayTap.groundFromRay(from, dir, groundY()) }
        sink().onDrag(
            DragSample(
                d.x,
                d.y,
                d.z,
                pxToMeters(d.x),
                -pxToMeters(d.y),
                pxToMeters(d.z),
                entity,
                uid,
                ground,
                input,
                SystemClock.uptimeMillis(),
                dockBar = target == TapTarget.DockBar,
                rayFrom = ray?.first,
                rayDir = ray?.second,
            ),
        )
    }

    fun onDragEnd(cancelled: Boolean) = sink().onDragEnd(cancelled, SystemClock.uptimeMillis())

    private fun rayOf(value: SpatialDragValue): Pair<Vec3, Vec3>? {
        val pose = value.inputDevicePose
        val raw = pose.rawPosition
        val root = space
        return runCatching {
            val position = Vector3(raw.x, raw.y, raw.z).let { p -> root?.convertPositionFrom(p, null) ?: p }
            val rotation = pose.rawRotation.toQuaternion().let { q -> root?.convertRotationFrom(q, null) ?: q }
            val forward = rotation.rotateVector(FORWARD)
            Vec3(position.x.toDouble(), position.y.toDouble(), position.z.toDouble()) to
                Vec3(forward.x.toDouble(), forward.y.toDouble(), forward.z.toDouble())
        }.getOrNull()
    }

    private companion object {
        val FORWARD = Vector3(0f, 0f, -1f)
        const val VIA_TAP = "tap"
        const val VIA_PRESS = "press"
        const val SYNTHETIC_POINTER = -1L
        const val HAND_Y_M = 1.1
        const val SYNTHETIC_STEPS = 20
        const val SYNTHETIC_HOLD_STEPS = 10
        const val SYNTHETIC_STEP_MS = 11L
    }
}
