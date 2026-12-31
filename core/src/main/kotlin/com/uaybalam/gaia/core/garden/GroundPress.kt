package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.geom.Quat
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import kotlin.math.hypot

enum class PressInput(val evt: String) {
    RAY("ray"),

    GAZE("gaze"),

    DIRECT("direct"),
}

object GroundPress {
    fun isTap(input: PressInput, durationMs: Long, turnDeg: Double): Boolean =
        when (input) {
            PressInput.RAY -> RayTap.isTap(durationMs, turnDeg)
            PressInput.GAZE, PressInput.DIRECT -> durationMs in 0..GardenConfig.HAND_TAP_MAX_MS
        }
}

class PressRelease<T>(
    val target: T,
    val hit: Vec3,
    val input: PressInput,
    val kind: String,
    val durationMs: Long,
    val turnDeg: Double,
    val travelM: Double,
    val consumed: Boolean = false,
) {
    val tap: Boolean get() = !consumed && GroundPress.isTap(input, durationMs, turnDeg)
}

class LongPress<T>(val pointer: Long, val target: T, val input: PressInput, val kind: String, val heldMs: Long)

class PressTracker<T> {
    private class Down<T>(
        val target: T,
        val hit: Vec3,
        val input: PressInput,
        val kind: String,
        val downMs: Long,
        val rotation: Quat?,
        val device: Vec3?,
    ) {
        var offered = false

        var consumed = false
    }

    private val downs = HashMap<Long, Down<T>>(MAX_POINTERS)

    val pressed: Int get() = downs.size

    fun down(pointer: Long, target: T, hit: Vec3, input: PressInput, kind: String, tMs: Long, rotation: Quat?, device: Vec3?) {
        downs[pointer] = Down(target, hit, input, kind, tMs, rotation, device)
    }

    fun up(pointer: Long, tMs: Long, rotation: Quat?, device: Vec3?): PressRelease<T>? {
        val down = downs.remove(pointer) ?: return null
        val turn = if (down.rotation != null && rotation != null) RayTap.turnDeg(down.rotation, rotation) else 0.0
        val travel = if (down.device != null && device != null) (device - down.device).length() else 0.0
        return PressRelease(down.target, down.hit, down.input, down.kind, tMs - down.downMs, turn, travel, down.consumed)
    }

    fun takeLongPress(nowMs: Long, minMs: Long, accept: (T) -> Boolean): LongPress<T>? {
        var best: Long? = null
        var bestDown: Down<T>? = null
        for ((pointer, down) in downs) {
            if (down.offered || down.consumed || nowMs - down.downMs < minMs || !accept(down.target)) continue
            if (bestDown == null || down.downMs < bestDown.downMs) {
                best = pointer
                bestDown = down
            }
        }
        val pointer = best ?: return null
        val down = bestDown ?: return null
        down.offered = true
        return LongPress(pointer, down.target, down.input, down.kind, nowMs - down.downMs)
    }

    fun consume(pointer: Long) {
        downs[pointer]?.consumed = true
    }

    fun consumeAll() {
        for (down in downs.values) down.consumed = true
    }

    fun forget(pointer: Long) {
        downs.remove(pointer)
    }

    fun clear() = downs.clear()

    private companion object {
        const val MAX_POINTERS = 4
    }
}

class TapDedupe(private val windowMs: Long = GardenConfig.TAP_DEDUPE_MS, private val radiusM: Double = GardenConfig.TAP_DEDUPE_M) {
    private var lastKey: Any? = null
    private var lastMs = NONE
    private var lastX = 0.0
    private var lastZ = 0.0
    private var lastHasSpot = false

    fun accept(key: Any?, at: Vec2?, tMs: Long): Boolean {
        val same =
            lastMs != NONE &&
                tMs - lastMs in 0..windowMs &&
                key == lastKey &&
                (at == null || !lastHasSpot || hypot(at.x - lastX, at.z - lastZ) <= radiusM)
        if (same) return false
        lastKey = key
        lastMs = tMs
        lastHasSpot = at != null
        lastX = at?.x ?: 0.0
        lastZ = at?.z ?: 0.0
        return true
    }

    fun reset() {
        lastKey = null
        lastMs = NONE
    }

    private companion object {
        const val NONE = Long.MIN_VALUE
    }
}

class DragSlop(private val slopM: Double = GardenConfig.HAND_DRAG_SLOP_M) {
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0

    var passed = false
        private set

    fun reset() {
        x = 0.0
        y = 0.0
        z = 0.0
        passed = false
    }

    fun add(dx: Double, dy: Double, dz: Double): Boolean {
        if (passed) return true
        x += dx
        y += dy
        z += dz
        if (x * x + y * y + z * z >= slopM * slopM) passed = true
        return false
    }
}

class ReleaseRewind(private val capacity: Int = DEFAULT_CAPACITY) {
    private val times = LongArray(capacity)
    private val xs = DoubleArray(capacity)
    private val zs = DoubleArray(capacity)
    private var count = 0
    private var next = 0

    fun reset() {
        count = 0
        next = 0
    }

    fun record(tMs: Long, x: Double, z: Double) {
        times[next] = tMs
        xs[next] = x
        zs[next] = z
        next = (next + 1) % capacity
        if (count < capacity) count++
    }

    fun at(endMs: Long, rewindMs: Long = GardenConfig.HAND_RELEASE_REWIND_MS): Vec2? {
        if (count == 0) return null
        val cutoff = endMs - rewindMs
        var oldest = -1
        for (k in 1..count) {
            val i = (next - k + capacity) % capacity
            if (times[i] <= cutoff) return Vec2(xs[i], zs[i])
            oldest = i
        }
        return Vec2(xs[oldest], zs[oldest])
    }

    private companion object {
        const val DEFAULT_CAPACITY = 16
    }
}
